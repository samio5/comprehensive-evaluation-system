"""Verify M2 against the seeded disposable MySQL stack used by tests/m1_review.py."""

from concurrent.futures import ThreadPoolExecutor
from io import BytesIO
from threading import Barrier
from xml.etree import ElementTree as xml
from zipfile import ZipFile

from playwright.sync_api import expect, sync_playwright

from m1_review import BASE, browser_login, check, choose, session


ROOT = "/api/score-entry"
SCORES = f"{ROOT}/base-scores"
DEDUCTIONS = f"{ROOT}/deductions"
XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
SPREADSHEET_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
NS = {"s": SPREADSHEET_NS}
SHEET = "xl/worksheets/sheet1.xml"
PERIOD_NAME = "M2 previous academic year"


def selection(class_id, period_id=1):
    return f"?classId={class_id}&periodId={period_id}"


def scoped_scores(actor, class_id, period_id=1):
    return {
        row["studentNumber"]: row["academicScore"]
        for row in check(actor.get(SCORES + selection(class_id, period_id)))
    }


def template(actor, class_id, period_id=1):
    response = actor.get(f"{SCORES}/template" + selection(class_id, period_id))
    assert response.ok, response.text()
    assert response.headers["content-type"] == XLSX
    assert "no-store" in response.headers["cache-control"]
    return response.body()


def fill_sheet(template_bytes, rows):
    """Keep the template scope and headers, and write the supplied data rows."""
    xml.register_namespace("", SPREADSHEET_NS)
    namespace = "{" + SPREADSHEET_NS + "}"
    output = BytesIO()
    with ZipFile(BytesIO(template_bytes)) as original, ZipFile(output, "w") as target:
        sheet = xml.fromstring(original.read(SHEET))
        data = sheet.find("s:sheetData", NS)
        for old_row in list(data)[2:]:
            data.remove(old_row)
        for index, values in enumerate(rows, 3):
            row = xml.SubElement(data, namespace + "row", r=str(index))
            for column, value in zip("AB", values):
                ref = f"{column}{index}"
                if isinstance(value, (int, float)):
                    cell = xml.SubElement(row, namespace + "c", r=ref, t="n")
                    xml.SubElement(cell, namespace + "v").text = str(value)
                else:
                    cell = xml.SubElement(row, namespace + "c", r=ref, t="inlineStr")
                    inline = xml.SubElement(cell, namespace + "is")
                    xml.SubElement(inline, namespace + "t").text = value
        dimension = sheet.find("s:dimension", NS)
        if dimension is not None:
            dimension.set("ref", f"A1:D{len(rows) + 2}")
        for path in original.namelist():
            target.writestr(path, xml.tostring(sheet) if path == SHEET else original.read(path))
    return output.getvalue()


def template_numbers(template_bytes):
    with ZipFile(BytesIO(template_bytes)) as workbook:
        strings = []
        if "xl/sharedStrings.xml" in workbook.namelist():
            strings = ["".join(item.itertext()) for item in xml.fromstring(workbook.read("xl/sharedStrings.xml"))]
        sheet = xml.fromstring(workbook.read(SHEET))
        students = []
        for row in list(sheet.find("s:sheetData", NS))[2:]:
            cell = row.find("s:c", NS)
            if cell.get("t") == "s":
                students.append(strings[int(cell.findtext("s:v", namespaces=NS))])
            else:
                students.append(cell.findtext("s:is/s:t", namespaces=NS))
        return students


def score_file(data):
    return {"name": "scores.xlsx", "mimeType": XLSX, "buffer": data}


def upload(actor, class_id, period_id, data, overwrite=False):
    return actor.post(f"{SCORES}/import{selection(class_id, period_id)}&overwrite={str(overwrite).lower()}",
                      multipart={"file": score_file(data)})


def save_score(actor, class_id, period_id, student, score):
    return actor.put(SCORES + selection(class_id, period_id),
                     data={"items": [{"studentId": student, "academicScore": score}]})


def deduction(student_id, points=1.25, category=6, reason="M2 REST deduction"):
    return {"studentId": student_id, "categoryId": category, "points": points, "reason": reason, "enteredBy": 999}


def rest_scope(playwright, admin, advisor):
    student, _ = session(playwright, "student")
    rep, _ = session(playwright, "rep")
    stranger, _ = session(playwright, "advisor2")
    anonymous = playwright.request.new_context(base_url=BASE)
    try:
        check(anonymous.get(SCORES + selection(1)), 401)
        assert [row["id"] for row in check(advisor.get(f"{ROOT}/classes"))] == [1, 2]
        assert [row["id"] for row in check(admin.get(f"{ROOT}/classes"))] == [1, 2, 3]
        assert [row["id"] for row in check(stranger.get(f"{ROOT}/classes"))] == [3]
        assert scoped_scores(admin, 3)["stu3002"] == 81.5
        for actor, class_id, member in [(student, 1, 5), (rep, 1, 5), (advisor, 3, 12), (stranger, 1, 5)]:
            for endpoint in (SCORES, f"{SCORES}/template", DEDUCTIONS):
                check(actor.get(endpoint + selection(class_id)), 403)
            check(save_score(actor, class_id, 1, member, 55), 403)
            check(upload(actor, class_id, 1, b"unreadable"), 403)
            check(actor.post(DEDUCTIONS + selection(class_id), data=deduction(member)), 403)
        assert template_numbers(template(advisor, 1)) == ["rep", "stu1003", "stu1004", "student"]
        assert template_numbers(template(admin, 3)) == ["rep3", "stu3002", "stu3003"]
        check(save_score(advisor, 1, 1, 12, 55), 403)
        check(advisor.post(DEDUCTIONS + selection(1), data=deduction(12)), 403)
        check(advisor.get(SCORES + selection(1, 99999)), 404)
        for value in (-0.01, 100.01, "88.256", "malformed"):
            check(save_score(advisor, 1, 1, 5, value), 400)
        for request in (deduction(5, points=0), deduction(5, points="1.005"), deduction(5, category=4),
                        deduction(5, reason="   "), deduction(5, reason="\u2003\t\u00a0")):
            check(advisor.post(DEDUCTIONS + selection(1), data=request), 400)
        assert scoped_scores(advisor, 1)["student"] == 82
        assert len(check(advisor.get(DEDUCTIONS + selection(1)))) == 1
    finally:
        for actor in (anonymous, student, rep, stranger):
            actor.dispose()
    print("REST: seed preservation, role checks, class scope and validation passed", flush=True)


def import_race(tokens, period):
    """Two authenticated callers try to save different values without replacement."""
    from json import loads
    from urllib.error import HTTPError
    from urllib.request import Request, urlopen

    barrier = Barrier(2)

    def send(arguments):
        token, workbook = arguments
        boundary = "CES-M2-score-race"
        start = (f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="scores.xlsx"\r\n'
                 f"Content-Type: {XLSX}\r\n\r\n").encode()
        request = Request(f"{BASE}{SCORES}/import{selection(2, period)}", method="POST",
                          data=start + workbook + f"\r\n--{boundary}--\r\n".encode(),
                          headers={"Authorization": f"Bearer {token}",
                                   "Content-Type": f"multipart/form-data; boundary={boundary}"})
        barrier.wait(timeout=5)
        try:
            with urlopen(request, timeout=20) as response:
                return response.status, loads(response.read())
        except HTTPError as error:
            return error.code, loads(error.read())

    with ThreadPoolExecutor(max_workers=2) as executor:
        results = list(executor.map(send, tokens))
    assert sorted(code for code, _ in results) == [200, 400], results
    assert next(body for code, body in results if code == 400)["data"]["errors"][0]["row"] == 3


def rest_import(admin, advisor, admin_token, advisor_token, period):
    blank = template(advisor, 2, period)
    bad = fill_sheet(blank, [("rep2", 91), ("stu3002", 45), ("unknown", 14), ("rep2", 90), ("stu2003", 1.234)])
    failure = upload(advisor, 2, period, bad)
    check(failure, 400)
    details = failure.json()["data"]
    assert details and [error["row"] for error in details["errors"]] == [4, 5, 6, 7], failure.text()
    assert scoped_scores(advisor, 2, period) == dict.fromkeys(["rep2", "stu2002", "stu2003"])
    check(upload(advisor, 2, 1, bad), 400)
    check(upload(advisor, 1, period, bad), 400)
    check(upload(advisor, 2, period, b"invalid workbook"), 400)
    first = fill_sheet(blank, [("rep2", 91), ("stu2003", 0)])
    assert check(upload(advisor, 2, period, first))["saved"] == 2
    assert check(upload(admin, 2, period, first))["unchanged"] == 2
    replacement = fill_sheet(blank, [("rep2", 92), ("stu2003", 0)])
    check(upload(advisor, 2, period, replacement), 400)
    assert scoped_scores(advisor, 2, period) == {"rep2": 91, "stu2002": None, "stu2003": 0}
    assert check(upload(admin, 2, period, replacement, overwrite=True))["saved"] == 1
    import_race([(admin_token, fill_sheet(blank, [("stu2002", 56)])),
                 (advisor_token, fill_sheet(blank, [("stu2002", 65)]))], period)
    assert scoped_scores(advisor, 2, period)["stu2002"] in (56, 65)
    assert scoped_scores(advisor, 2)["rep2"] == 84
    print("REST: invalid workbook and scope, atomic row validation, replacement, retry and concurrent import passed", flush=True)


def add_browser_deduction(page, student, reason):
    page.get_by_role("button", name="Add deduction").click()
    dialog = page.get_by_role("dialog")
    choose(page, "Student", student)
    expect(dialog.get_by_role("combobox", name="Category")).to_have_text("Disciplinary Deductions")
    dialog.get_by_label("Points").fill("2.75")
    dialog.get_by_label("Reason").fill(reason)
    dialog.get_by_role("button", name="Record deduction").click()
    expect(dialog).to_be_hidden()
    expect(page.get_by_role("row").filter(has_text=reason)).to_contain_text("2.75")


def advisor_browser(browser, advisor, period):
    context, page = browser_login(browser, "advisor")
    try:
        page.get_by_role("link", name="Base Scores").first.click()
        score = page.get_by_role("spinbutton", name="Academic score for student", exact=True)
        expect(score).to_have_value("82")
        score.fill("90.25")
        page.get_by_role("button", name="Save changes").click()
        expect(page.get_by_role("row").filter(has=score).get_by_text("Saved", exact=True)).to_be_visible()
        expect(score).to_have_value("90.25")
        assert scoped_scores(advisor, 1)["student"] == 90.25
        choose(page, "Period", PERIOD_NAME)
        expect(page.get_by_role("row").filter(has=score).get_by_text("Missing")).to_be_visible()
        score.fill("0")
        page.get_by_role("button", name="Save changes").click()
        expect(page.get_by_role("row").filter(has=score).get_by_text("Saved", exact=True)).to_be_visible()
        expect(score).to_have_value("0")
        with page.expect_download() as downloaded:
            page.get_by_role("button", name="Template", exact=True).click()
        workbook = downloaded.value.path().read_bytes()
        assert template_numbers(workbook) == ["rep", "stu1003", "stu1004", "student"]
        page.get_by_role("button", name="Import Excel").click()
        dialog = page.get_by_role("dialog")
        bad = fill_sheet(workbook, [("rep", 70), ("stu3002", 80)])
        dialog.get_by_label("Excel workbook").set_input_files(
            {"name": "scores.xlsx", "mimeType": XLSX, "buffer": bad})
        dialog.get_by_role("button", name="Import scores").click()
        expect(dialog.get_by_text("Row 4 · Student number is unavailable in the selected class")).to_be_visible()
        assert scoped_scores(advisor, 1, period)["rep"] is None
        fixed = fill_sheet(workbook, [("rep", 70.25), ("student", 0)])
        dialog.get_by_label("Excel workbook").set_input_files(
            {"name": "scores.xlsx", "mimeType": XLSX, "buffer": fixed})
        dialog.get_by_role("button", name="Import scores").click()
        expect(dialog).to_be_hidden()
        expect(page.get_by_role("spinbutton", name="Academic score for rep", exact=True)).to_have_value("70.25")
        page.get_by_role("link", name="Deductions").first.click()
        expect(page.get_by_text("Warning for missing the dormitory safety inspection")).to_be_visible()
        choose(page, "Period", PERIOD_NAME)
        add_browser_deduction(page, "student · Zhang Wei", "M2 advisor browser deduction")
        record = check(advisor.get(DEDUCTIONS + selection(1, period)))[0]
        assert record["enteredBy"] == 2 and record["enteredByName"] == "Wang Fang"
    finally:
        context.close()


def admin_and_denied_browser(browser, admin, period):
    context, page = browser_login(browser, "admin")
    try:
        page.goto(f"{BASE}/base-scores")
        choose(page, "Class", "2024 Software Engineering 1")
        choose(page, "Period", PERIOD_NAME)
        with page.expect_download() as downloaded:
            page.get_by_role("button", name="Template", exact=True).click()
        workbook = downloaded.value.path().read_bytes()
        assert template_numbers(workbook) == ["rep3", "stu3002", "stu3003"]
        page.get_by_role("button", name="Import Excel").click()
        dialog = page.get_by_role("dialog")
        dialog.get_by_label("Excel workbook").set_input_files(
            {"name": "scores.xlsx", "mimeType": XLSX, "buffer": fill_sheet(workbook, [("stu3002", 100)])})
        dialog.get_by_role("button", name="Import scores").click()
        expect(dialog).to_be_hidden()
        expect(page.get_by_role("spinbutton", name="Academic score for stu3002")).to_have_value("100")
        page.goto(f"{BASE}/deductions")
        choose(page, "Class", "2024 Software Engineering 1")
        choose(page, "Period", PERIOD_NAME)
        add_browser_deduction(page, "stu3002 · Zhu Qing", "M2 admin browser deduction")
        assert check(admin.get(DEDUCTIONS + selection(3, period)))[0]["enteredBy"] == 1
    finally:
        context.close()
    for username in ("student", "rep"):
        context, page = browser_login(browser, username)
        try:
            for path in ("base-scores", "deductions"):
                page.goto(f"{BASE}/{path}")
                expect(page.get_by_role("heading", name="You do not have permission to view this page.")).to_be_visible()
        finally:
            context.close()
    print("Chrome: advisor and admin score entry, Excel download/import and deduction entry, student and rep denials passed",
          flush=True)


def main():
    with sync_playwright() as playwright:
        advisor, advisor_token = session(playwright, "advisor")
        admin, admin_token = session(playwright, "admin")
        rest_scope(playwright, admin, advisor)
        period = check(admin.post("/api/admin/periods", data={
            "name": PERIOD_NAME, "startDate": "2024-09-01", "endDate": "2025-08-31", "scoreMode": "SUM",
        }))["id"]
        rest_import(admin, advisor, admin_token, advisor_token, period)
        browser = playwright.chromium.launch(channel="chrome", headless=True)
        try:
            print(f"Chrome {browser.version}", flush=True)
            advisor_browser(browser, advisor, period)
            admin_and_denied_browser(browser, admin, period)
        finally:
            browser.close()
            advisor.dispose()
            admin.dispose()


if __name__ == "__main__":
    main()
