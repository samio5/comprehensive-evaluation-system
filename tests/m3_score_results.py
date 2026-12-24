"""Verify the original MVP results in Chrome and REST against a fresh MySQL 8 seed."""

import os
from pathlib import Path

from playwright.sync_api import expect, sync_playwright

from m1_review import BASE, browser_login, check, choose, decide, detail, draft, session, submit
from m2_score_entry import DEDUCTIONS, deduction, save_score, selection


API = "/api/score-results"
OTHER_PERIOD = "M3 calculation verification"


def recalculate(actor, period=1, status=200, **scope):
    return check(actor.post(f"{API}/recalculate", data={"periodId": period, **scope}), status)


def ranks(actor, period=1, status=200, **scope):
    return check(actor.get(f"{API}/rankings", params={"periodId": period, **scope}), status)


def breakdown(actor, student=None, period=1, status=200):
    path = "mine" if student is None else f"students/{student}"
    return check(actor.get(f"{API}/{path}", params={"periodId": period}), status)


def snapshot(actor, period, class_id):
    return ranks(actor, period, classId=class_id)


def published_score(admin, student, period):
    score = breakdown(admin, student, period)
    return {key: value for key, value in score.items() if key not in ("classRank", "majorRank")}


def capture(page, name):
    evidence = os.environ.get("CES_TEST_EVIDENCE")
    if evidence:
        page.screenshot(path=Path(evidence) / f"{name}.png", full_page=True)


def seed_and_scope(playwright, admin, advisor, student, rep):
    anonymous = playwright.request.new_context(base_url=BASE)
    try:
        check(anonymous.get(f"{API}/options"), 401)
    finally:
        anonymous.dispose()
    assert breakdown(student) is None
    recalculate(admin, majorId=1)
    recalculate(admin, majorId=2)
    assert breakdown(student)["totalScore"] == 85
    assert breakdown(admin, 7)["totalScore"] == 74
    assert breakdown(student)["majorRank"] is None
    assert breakdown(rep)["totalScore"] == 86.50
    assert len(ranks(admin, majorId=1)) == 7
    assert len(ranks(admin, majorId=2)) == 3
    assert len(ranks(rep, classId=1)) == 4
    for actor in (student, rep):
        ranks(actor, status=403, classId=2)
        ranks(actor, status=403, majorId=1)
        recalculate(actor, status=403, classId=1)
        breakdown(actor, 6, status=403)
    ranks(advisor, status=403, classId=3)
    ranks(advisor, status=403, majorId=2)
    recalculate(advisor, status=403, classId=3)
    recalculate(advisor, status=403, majorId=2)
    assert breakdown(advisor, 12, status=403) == breakdown(advisor, 999, status=403)
    ranks(admin, status=400, classId=1, majorId=1)
    ranks(admin, 999, 404, classId=1)
    old = snapshot(admin, 1, 1)
    recalculate(admin, classId=1)
    assert old == snapshot(admin, 1, 1)
    print("REST: seed 85 and 74, approved-only points, role and class denials, deterministic recalculation passed", flush=True)


def verify_browser(browser, period):
    for username in ("student", "rep"):
        context, page = browser_login(browser, username)
        try:
            page.get_by_role("link", name="My Score", exact=True).first.click()
            expect(page.get_by_role("heading", name="My Score")).to_be_visible()
            expect(page.get_by_text("85.00" if username == "student" else "86.50", exact=True)).to_be_visible()
            if username == "student":
                capture(page, "student-breakdown")
            page.get_by_role("link", name="Class Ranking", exact=True).first.click()
            expect(page.get_by_role("row")).to_have_count(5)
            expect(page.get_by_role("button", name="Recalculate")).to_have_count(0)
            expect(page.get_by_role("link", name="Liu Yang", exact=True)).to_have_count(0)
            page.goto(f"{BASE}/rankings/6?periodId=1")
            expect(page.get_by_role("heading", name="You do not have permission to view this page.")).to_be_visible()
        finally:
            context.close()

    context, page = browser_login(browser, "advisor")
    try:
        page.get_by_role("link", name="Rankings", exact=True).first.click()
        choose(page, "Period", OTHER_PERIOD)
        expect(page.get_by_role("row")).to_have_count(5)
        page.get_by_role("button", name="Recalculate", exact=True).click()
        expect(page.get_by_text("Scores recalculated.")).to_be_visible()
        choose(page, "Scope", "Major")
        expect(page.get_by_role("row")).to_have_count(5)
        expect(page.get_by_role("row").filter(has_text="Zhang Wei").get_by_role("cell").first).to_have_text("3")
        expect(page.get_by_text("Wu Hao", exact=True)).to_have_count(0)
        capture(page, "advisor-major-ranks")
        page.get_by_role("link", name="Zhang Wei", exact=True).click()
        page.wait_for_url(f"{BASE}/rankings/5?periodId={period}")
        expect(page.get_by_role("heading", name="Score Breakdown")).to_be_visible()
        expect(page.get_by_text("85.00", exact=True)).to_be_visible()
        page.goto(f"{BASE}/rankings/8?periodId={period}")
        expect(page.get_by_role("alert")).to_contain_text("access")
    finally:
        context.close()

    context, page = browser_login(browser, "admin")
    try:
        page.goto(f"{BASE}/rankings")
        choose(page, "Class", "2024 Software Engineering 1")
        page.get_by_role("link", name="Hu Bo", exact=True).click()
        page.wait_for_url(f"{BASE}/rankings/13?periodId=1")
        expect(page.get_by_role("heading", name="Score Breakdown")).to_be_visible()
        expect(page.get_by_text("87.00", exact=True)).to_be_visible()
    finally:
        context.close()
    print("Chrome: all four roles, own score, class-only view, filters, recalculation, true major rank and drill-down passed", flush=True)


def set_period(admin, period):
    check(admin.put(f"/api/admin/periods/{period}/activate"))


def pending_application(owner, rep, suffix):
    app, _ = draft(owner, f"M3 result {suffix}")
    submit(owner, app["id"])
    decide(rep, detail(rep, app["id"]), "APPROVE")
    return detail(owner, app["id"])


def batch(advisor, apps, status=200, stale_last=False):
    items = [{"applicationId": app["id"], "version": app["version"], "finalPoints": 6.25} for app in apps]
    if stale_last:
        items[-1]["version"] -= 1
    return check(advisor.post("/api/review/batch-confirm", data={"items": items}), status)


def review_and_weight(admin, advisor, student, rep, period, settings):
    outside = [published_score(admin, 8, p) for p in (1, period)]
    set_period(admin, period)
    try:
        single = pending_application(student, rep, "single")
        first = pending_application(student, rep, "first")
        second = pending_application(student, rep, "second")
    finally:
        set_period(admin, 1)
    decide(advisor, single, "CONFIRM", finalPoints=0)
    assert detail(student, single["id"])["status"] == "APPROVED"
    assert breakdown(student, period=period)["totalScore"] == 85
    assert [published_score(admin, 8, p) for p in (1, period)] == outside

    earlier = pending_application(student, rep, "other period")
    before = [breakdown(student, period=p) for p in (1, period)]
    app_before = [detail(student, app["id"]) for app in (first, second, earlier)]
    assert "Batch item 3" in batch(advisor, [first, second, earlier], status=409, stale_last=True)
    assert before == [breakdown(student, period=p) for p in (1, period)]
    assert app_before == [detail(student, app["id"]) for app in (first, second, earlier)]
    batch(advisor, [first, second, earlier])
    assert breakdown(student)["totalScore"] == 91.25
    assert breakdown(student, period=period)["totalScore"] == 95
    assert breakdown(student, period=period)["bonusScore"] == 10
    assert [published_score(admin, 8, p) for p in (1, period)] == outside
    for app in (first, second, earlier):
        assert detail(student, app["id"])["status"] == "APPROVED"
    same = breakdown(student, period=period)
    batch(advisor, [first, second], status=409)
    assert same == breakdown(student, period=period)

    check(save_score(advisor, 1, period, 5, 82.02))
    for points in (15.25, 19.75):
        check(advisor.post(DEDUCTIONS + selection(1, period), data=deduction(5, points=points)))
    check(admin.put(f"/api/admin/periods/{period}", data={**settings, "scoreMode": "WEIGHTED"}))
    assert same == breakdown(student, period=period)
    recalculate(advisor, period, classId=1)
    weighted = breakdown(student, period=period)
    assert weighted["scoreMode"] == "WEIGHTED"
    assert weighted["totalScore"] == 20.21 and weighted["deductionScore"] == 30
    assert weighted["items"][-1]["contribution"] == -30
    assert breakdown(student)["totalScore"] == 91.25
    assert published_score(admin, 8, period) == outside[1]
    ranks(advisor, period, status=409, majorId=1)
    recalculate(admin, period, majorId=1)
    assert ranks(advisor, period, majorId=1)
    print("REST: single and multi-period batch publication preserved unassigned scores. Retry, rollback, caps and weighting passed", flush=True)


def calculation_failure_rolls_back(admin, advisor, student, rep, period):
    sum_app = pending_application(student, rep, "rollback SUM")
    set_period(admin, period)
    try:
        weighted_app = pending_application(student, rep, "rollback WEIGHTED")
    finally:
        set_period(admin, 1)

    apps = [sum_app, weighted_app]
    before = [breakdown(student, period=p) for p in (1, period)]
    app_before = [detail(student, app["id"]) for app in apps]
    categories = check(admin.get("/api/admin/categories"))
    academic = next(category for category in categories if category["type"] == "BASE")
    endpoint = f"/api/admin/categories/{academic['id']}"
    check(admin.put(endpoint, data={**academic, "enabled": 0}))
    try:
        assert "enabled academic base category" in batch(advisor, apps, status=409)
        assert before == [breakdown(student, period=p) for p in (1, period)]
        assert app_before == [detail(student, app["id"]) for app in apps]
    finally:
        check(admin.put(endpoint, data=academic))
    batch(advisor, apps)
    assert breakdown(student)["totalScore"] == 92
    print("REST: calculation failure rolls back both periods, decisions and history, and the batch can be retried", flush=True)


def main():
    with sync_playwright() as playwright:
        admin, _ = session(playwright, "admin")
        advisor, _ = session(playwright, "advisor")
        student, _ = session(playwright, "student")
        rep, _ = session(playwright, "rep")
        try:
            seed_and_scope(playwright, admin, advisor, student, rep)
            settings = {"name": OTHER_PERIOD, "startDate": "2023-09-01", "endDate": "2024-08-31", "scoreMode": "SUM"}
            period = check(admin.post("/api/admin/periods", data=settings))["id"]
            for member, score in ((4, 98), (5, 85), (6, 85), (7, 74)):
                check(save_score(advisor, 1, period, member, score))
            check(save_score(advisor, 2, period, 8, 90))
            check(save_score(admin, 2, 1, 8, 11))
            check(admin.put("/api/admin/users/2/classes", data={"classIds": [1]}))
            try:
                recalculate(advisor, period, classId=1)
                assert breakdown(admin, 8, period) is None
                ranks(advisor, period, status=409, majorId=1)
                assert [row["ranking"] for row in ranks(rep, period, classId=1)] == [1, 2, 2, 4]
                recalculate(admin, period, classId=2)
                outside = published_score(admin, 8, period)
                check(save_score(admin, 2, period, 8, 15))
                recalculate(advisor, period, classId=1)
                assert published_score(admin, 8, period) == outside
                recalculate(advisor, period, majorId=1)
                assert published_score(admin, 8, period) == outside
                assert [row["ranking"] for row in ranks(advisor, period, majorId=1)] == [1, 3, 3, 5]
                assert breakdown(admin, 9, period)["baseScore"] == 0
                print("REST: advisor class and major recalculation preserved unassigned scores and real MySQL rank gaps", flush=True)
                browser = playwright.chromium.launch(channel="chrome", headless=True)
                try:
                    print(f"Chrome {browser.version}", flush=True)
                    verify_browser(browser, period)
                finally:
                    browser.close()
                review_and_weight(admin, advisor, student, rep, period, settings)
                calculation_failure_rolls_back(admin, advisor, student, rep, period)
            finally:
                check(save_score(admin, 2, 1, 8, 84))
                check(admin.put("/api/admin/users/2/classes", data={"classIds": [1, 2]}))
        finally:
            for actor in (admin, advisor, student, rep):
                actor.dispose()


if __name__ == "__main__":
    main()
