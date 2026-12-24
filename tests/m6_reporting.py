"""Verify M6 downloads and charts in Chrome and REST using a fresh disposable MySQL seed."""

import os
import re
from contextlib import ExitStack
from decimal import Decimal
from io import BytesIO
from pathlib import Path
from xml.etree import ElementTree as ET
from zipfile import ZipFile

from playwright.sync_api import expect, sync_playwright

from m1_review import BASE, browser_login, check, choose, session
from m2_score_entry import save_score
from m3_score_results import breakdown, capture, ranks, recalculate


REPORTS = "/api/reports"
EMPTY_PERIOD = "M6 Unpublished Period"
MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
NS = {"x": "http://schemas.openxmlformats.org/spreadsheetml/2006/main"}


def read_sheet(book, index):
    with ZipFile(BytesIO(book)) as file:
        strings = []
        if "xl/sharedStrings.xml" in file.namelist():
            strings = ["".join(item.itertext()) for item in ET.fromstring(file.read("xl/sharedStrings.xml"))]
        sheet = ET.fromstring(file.read(f"xl/worksheets/sheet{index}.xml"))
        cells = {}
        for cell in sheet.findall(".//x:c", NS):
            value = cell.findtext("x:v", namespaces=NS)
            kind = cell.get("t")
            if kind == "s":
                value = strings[int(value)]
            elif kind == "inlineStr":
                value = cell.findtext("x:is/x:t", namespaces=NS)
            elif value is not None and kind in (None, "n"):
                value = Decimal(value)
            assert cell.find("x:f", NS) is None
            cells[cell.get("r")] = value
        return cells


def workbook(actor, path, filename, period=1, **scope):
    response = actor.get(f"{REPORTS}/{path}", params={"periodId": period, **scope})
    assert response.status == 200, response.text() if response.status != 200 else response.url
    assert response.headers["content-type"] == MIME
    assert response.headers["cache-control"] == "no-store"
    assert response.headers["content-disposition"] == f'attachment; filename="{filename}"'
    return response.body()


def statistics(actor, period=1, status=200, **scope):
    return check(actor.get(f"{REPORTS}/statistics", params={"periodId": period, **scope}), status)


def counts(rows, key):
    return {row[key]: row["count"] for row in rows}


def verify_rank_values(book, ui, expected):
    sheet = read_sheet(book, 1)
    assert sheet["A4"] == "Rank" and sheet["G4"] == "Total"
    assert [ui_row["ranking"] for ui_row in ui] == expected
    for index, row in enumerate(ui, 5):
        values = [sheet[f"{column}{index}"] for column in "ABCDEFG"]
        assert all(isinstance(values[i], Decimal) for i in (0, 3, 4, 5, 6))
        assert values == [row["ranking"], row["studentName"], row["className"],
                          *(Decimal(str(row[key])) for key in ("baseScore", "bonusScore", "deductionScore", "totalScore"))]
    assert f"A{5 + len(ui)}" not in sheet


def verify_student_values(book, score, major_rank):
    summary, items = read_sheet(book, 1), read_sheet(book, 2)
    assert summary["B3"] == "Zhang Wei" and summary["B5"] == "2025-2026 Academic Year"
    for row, field in enumerate(("baseScore", "bonusScore", "deductionScore", "totalScore", "classRank"), 9):
        assert summary[f"B{row}"] == Decimal(str(score[field]))
    assert summary["B14"] == major_rank
    assert items["A3"] == "Volunteer Service" and items["C3"] == items["D3"] == Decimal(3)


def verify_rest(admin, advisor, outside, rep, student, anonymous):
    def direct(actor, path):
        return actor.get(f"{REPORTS}/{path}")

    check(admin.put("/api/admin/users/2/classes", data={"classIds": [1]}))
    period = check(admin.post("/api/admin/periods", data={
        "name": EMPTY_PERIOD, "startDate": "2028-09-01", "endDate": "2029-08-31", "scoreMode": "SUM",
    }))["id"]
    for actor, status in ((anonymous, 401), (rep, 403), (student, 403)):
        for path in ("statistics?periodId=1", "rankings.xlsx?periodId=1&classId=1", "students/5.xlsx?periodId=1"):
            check(direct(actor, path), status)
    for path in ("statistics?periodId=1&classId=2", "statistics?periodId=1&majorId=2",
                 "rankings.xlsx?periodId=1&classId=2", "rankings.xlsx?periodId=1&majorId=2"):
        check(direct(advisor, path), 403)
    hidden_student = check(direct(advisor, "students/12.xlsx?periodId=1"), 403)
    assert hidden_student == check(direct(advisor, "students/9999.xlsx?periodId=1"), 403)
    assert check(direct(outside, "students/5.xlsx?periodId=1"), 403)
    statistics(admin, status=400, classId=1, majorId=1)
    statistics(admin, period=9999, status=404)

    initial = statistics(advisor, classId=1)
    assert initial["publishedStudents"] == 0 and initial["submittedApplications"] == 5
    assert counts(initial["applicationsByCategory"], "categoryId") == {2: 1, 3: 1, 4: 1, 5: 2}
    assert counts(initial["reviewProgress"], "status") == {
        "PENDING_REP": 1, "PENDING_ADVISOR": 1, "RETURNED": 1, "APPROVED": 1, "REJECTED": 1,
    }
    assert statistics(advisor, majorId=1) == initial == statistics(advisor)
    assert statistics(admin)["submittedApplications"] == 7
    assert statistics(outside)["submittedApplications"] == 1

    empty = workbook(advisor, "rankings.xlsx", f"rankings-class-1-period-{period}.xlsx", period, classId=1)
    assert read_sheet(empty, 1)["A5"] == "No published results for this selection"
    check(direct(advisor, f"students/5.xlsx?periodId={period}"), 409)
    assert statistics(advisor, period)["submittedApplications"] == 0
    assert statistics(advisor, period)["publishedStudents"] == 0

    check(save_score(advisor, 1, 1, 4, 85))
    recalculate(advisor, classId=1)
    check(direct(advisor, "rankings.xlsx?periodId=1&majorId=1"), 409)
    verify_student_values(workbook(advisor, "students/5.xlsx", "student-5-period-1.xlsx"),
                          breakdown(advisor, 5), "Unavailable")
    recalculate(admin, majorId=1)
    recalculate(admin, majorId=2)
    before = breakdown(advisor, 5)
    check(save_score(advisor, 1, 1, 5, 70))
    class_book = workbook(advisor, "rankings.xlsx", "rankings-class-1-period-1.xlsx", classId=1)
    verify_rank_values(class_book, ranks(advisor, classId=1), [1, 2, 2, 4])
    major_book = workbook(advisor, "rankings.xlsx", "rankings-major-1-period-1.xlsx", majorId=1)
    verify_rank_values(major_book, ranks(advisor, majorId=1), [2, 3, 3, 7])
    admin_book = workbook(admin, "rankings.xlsx", "rankings-class-3-period-1.xlsx", classId=3)
    verify_rank_values(admin_book, ranks(admin, classId=3), [1, 2, 3])
    personal = workbook(advisor, "students/5.xlsx", "student-5-period-1.xlsx")
    verify_student_values(personal, before, Decimal(3))
    assert breakdown(advisor, 5) == before
    final = statistics(advisor)
    assert final["publishedStudents"] == 4
    assert counts(final["scoreDistribution"], "label") == {
        "<0": 0, "0–<60": 0, "60–<70": 0, "70–<80": 1, "80–<90": 3, "90–<100": 0, "100+": 0,
    }
    assert statistics(advisor, majorId=1) == final
    assert statistics(admin, majorId=1)["publishedStudents"] == 7
    assert statistics(admin)["publishedStudents"] == 10
    assert counts(statistics(admin)["scoreDistribution"], "label")["100+"] == 1
    if evidence := os.environ.get("CES_TEST_EVIDENCE"):
        for name, book in (("m6-class.xlsx", class_book), ("m6-major.xlsx", major_book), ("m6-student.xlsx", personal)):
            Path(evidence, name).write_bytes(book)
    print("REST and XLSX: scoped filters, unavailable period and rank, ties and gaps, numeric parity and known counts passed.")


def download(page, name):
    with page.expect_download() as event:
        page.get_by_role("button", name=name, exact=True).click()
    return event.value.suggested_filename, Path(event.value.path()).read_bytes()


def compare_ranking_table(page, workbook, count):
    sheet = read_sheet(workbook, 1)
    rows = page.get_by_role("row")
    expect(rows).to_have_count(count + 1)
    for index in range(count):
        values = [sheet[f"{column}{index + 5}"] for column in "ABCDEFG"]
        expected = [str(int(values[0])), *values[1:3], *(f"{value:.2f}" for value in values[3:])]
        assert rows.nth(index + 1).get_by_role("cell").all_text_contents() == expected


def verify_chrome(browser, advisor):
    context, page = browser_login(browser, "advisor")
    try:
        page.goto(f"{BASE}/statistics")
        page.wait_for_load_state("networkidle")
        score_chart = page.get_by_role("img", name=re.compile("^Score distribution"))
        category_chart = page.get_by_role("img", name=re.compile("^Applications by category"))
        progress_chart = page.get_by_role("img", name=re.compile("^Review progress"))
        expect(score_chart.locator("svg")).to_be_visible()
        expect(score_chart.locator("svg text").filter(has_text=re.compile("^3$")).last).to_be_visible()
        expect(category_chart).to_have_attribute("aria-label", re.compile("Competition Awards: 2"))
        expect(progress_chart).to_have_attribute("aria-label", re.compile("Returned: 1"))
        expect(page.get_by_text("2 of 5 applications approved or rejected.", exact=False)).to_be_visible()
        capture(page, "m6-advisor-statistics")
        page.set_viewport_size({"width": 390, "height": 844})
        expect(score_chart.locator("svg")).to_be_visible()
        assert page.evaluate("document.documentElement.scrollWidth === window.innerWidth")
        capture(page, "m6-mobile-statistics")
        page.set_viewport_size({"width": 1280, "height": 720})

        choose(page, "Scope", "Class")
        page.get_by_role("combobox", name="Class", exact=True).click()
        expect(page.get_by_role("option", name="2024 Computer Science 1")).to_be_visible()
        expect(page.get_by_role("option")).to_have_count(1)
        page.keyboard.press("Escape")
        choose(page, "Period", EMPTY_PERIOD)
        expect(page.get_by_text("No published results for this selection.")).to_be_visible()
        expect(page.get_by_text("No submitted applications to review.")).to_be_visible()

        def statistics_failure(route):
            expect(page.get_by_text("Loading statistics…", exact=True)).to_be_visible()
            route.fulfill(status=500, json={"code": 500, "message": "Statistics test failure"})

        page.route("**/api/reports/statistics?*", statistics_failure)
        choose(page, "Period", "2025-2026 Academic Year")
        expect(page.get_by_role("alert")).to_contain_text("Statistics test failure")
        expect(score_chart).to_have_count(0)
        page.unroute("**/api/reports/statistics?*")
        page.get_by_role("button", name="Retry").click()
        expect(score_chart.locator("svg")).to_be_visible()

        page.get_by_role("link", name="Export", exact=True).first.click()
        expect(page.get_by_role("heading", name="Export", exact=True)).to_be_visible()
        filename, ranking = download(page, "Download ranking sheet")
        assert filename == "rankings-class-1-period-1.xlsx"
        verify_rank_values(ranking, ranks(advisor, classId=1), [1, 2, 2, 4])
        compare_ranking_table(page, ranking, 4)
        choose(page, "Scope", "Major")
        filename, ranking = download(page, "Download ranking sheet")
        assert filename == "rankings-major-1-period-1.xlsx"
        verify_rank_values(ranking, ranks(advisor, majorId=1), [2, 3, 3, 7])
        compare_ranking_table(page, ranking, 4)
        capture(page, "m6-advisor-export")
        page.get_by_role("link", name="Zhang Wei", exact=True).click()
        expect(page.get_by_role("heading", name="Score Breakdown")).to_be_visible()
        total = page.locator('[data-slot="card"]').filter(has_text="Total score")
        expect(total.get_by_text("85.00", exact=True)).to_be_visible()
        filename, student = download(page, "Download student report")
        assert filename == "student-5-period-1.xlsx"
        verify_student_values(student, breakdown(advisor, 5), Decimal(3))
        capture(page, "m6-student-export")
    finally:
        context.close()

    for actor in ("student", "rep"):
        context, page = browser_login(browser, actor)
        try:
            for route in ("statistics", "export"):
                page.goto(f"{BASE}/{route}")
                expect(page.get_by_role("heading", name="You do not have permission to view this page.")).to_be_visible()
        finally:
            context.close()

    context, page = browser_login(browser, "admin")
    try:
        page.goto(f"{BASE}/statistics")
        expect(page.get_by_text("10 published student results by total score.")).to_be_visible()
        choose(page, "Scope", "Major")
        choose(page, "Major", "Software Engineering")
        expect(page.get_by_text("3 published student results by total score.")).to_be_visible()
        expect(page.get_by_text("1 submitted application across categories.")).to_be_visible()
        capture(page, "m6-admin-statistics")
    finally:
        context.close()
    print("Chrome: chart SVG, scope, mobile layout, empty and retry states, route guards and workbook downloads passed.")


def main():
    with sync_playwright() as playwright, ExitStack() as cleanup:
        actors = [session(playwright, username)[0] for username in ("admin", "advisor", "advisor2", "rep", "student")]
        anonymous = playwright.request.new_context(base_url=BASE)
        for actor in [*actors, anonymous]:
            cleanup.callback(actor.dispose)
        verify_rest(*actors, anonymous)
        browser = playwright.chromium.launch(channel="chrome", headless=True)
        cleanup.callback(browser.close)
        verify_chrome(browser, actors[1])


if __name__ == "__main__":
    main()
