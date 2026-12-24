"""Capture the MVP example, then verify CR-6A on the same disposable MySQL database."""

import argparse
import json
import os
from contextlib import ExitStack
from pathlib import Path

from playwright.sync_api import expect, sync_playwright

from m1_review import BASE, PROOF, browser_login, check, decide, detail, session, submit
from m3_score_results import breakdown, capture, recalculate, set_period


CATEGORY = "Cultural & Sports Activities"
CATEGORIES = "/api/admin/categories"


def sports_claim(owner, suffix):
    app = check(owner.post("/api/applications", data={
        "categoryId": 3, "ruleId": 4, "title": f"CR-6A sports {suffix}", "claimedPoints": 3,
    }))
    check(owner.post(f"/api/applications/{app['id']}/attachments", multipart={
        "file": {"name": "proof.png", "mimeType": "image/png", "buffer": PROOF},
    }))
    submit(owner, app["id"])
    return app["id"]


def approve(owner, rep, advisor, suffix, points):
    app_id = sports_claim(owner, suffix)
    decide(rep, detail(rep, app_id), "APPROVE")
    decide(advisor, detail(advisor, app_id), "CONFIRM", finalPoints=points)


def bonus(score, name=CATEGORY):
    return next(item for item in score["items"] if item["type"] == "BONUS" and item["name"] == name)


def assert_points(score, raw, effective, name=CATEGORY):
    item = bonus(score, name)
    assert (item["rawPoints"], item["points"]) == (raw, effective), item


def record(score, name):
    evidence = os.environ.get("CES_TEST_EVIDENCE")
    if evidence:
        (Path(evidence) / f"{name}.json").write_text(json.dumps(score, indent=2), encoding="utf-8")


def show_my_score(browser, cells, screenshot, baseline=False):
    context, page = browser_login(browser, "student")
    try:
        page.get_by_role("link", name="My Score", exact=True).first.click()
        row = page.get_by_role("row").filter(has_text=CATEGORY)
        expect(row.get_by_role("cell")).to_have_text(cells)
        if baseline:
            expect(page.get_by_role("columnheader", name="Raw points")).to_have_count(0)
        else:
            expect(page.get_by_role("columnheader", name="Raw points")).to_be_visible()
            expect(page.get_by_role("columnheader", name="Effective points")).to_be_visible()
        capture(page, screenshot)
    finally:
        context.close()


def capture_baseline(browser, admin, advisor, student, rep, classmate):
    assert next(row for row in check(admin.get(CATEGORIES)) if row["id"] == 3)["maxPoints"] == 10
    for points, suffix in ((6, "first"), (4, "second"), (3, "third")):
        approve(student, rep, advisor, suffix, points)
        assert bonus(breakdown(student))["points"] == (6 if points == 6 else 10)

    approve(classmate, rep, advisor, "exactly at cap", 10)
    sports_claim(student, "pending")
    for status in ("RETURN", "REJECT"):
        app_id = sports_claim(student, status)
        decide(rep, detail(rep, app_id), status, comment="CR-6A exclusion fixture")

    score = breakdown(student)
    assert score["totalScore"] == 95 and "rawPoints" not in bonus(score)
    record(score, "before-m4")
    show_my_score(browser, [CATEGORY, "Bonus", "10"], "before-m4", baseline=True)
    print("MVP: awards 6, 4 and 3 publish effective 10 and total 95, with no raw value", flush=True)


def edit_cap(browser, maximum):
    context, page = browser_login(browser, "admin")
    try:
        page.goto(f"{BASE}/admin/categories")
        page.get_by_role("button", name=f"Edit {CATEGORY}").click()
        dialog = page.get_by_role("dialog")
        dialog.get_by_label("Max points").fill(str(maximum))
        dialog.get_by_role("button", name="Save").click()
        expect(dialog).to_have_count(0)
        expect(page.get_by_role("row").filter(has_text=CATEGORY).get_by_text(str(maximum), exact=True)).to_be_visible()
        capture(page, "admin-decimal-cap")
    finally:
        context.close()


def verify_upgrade(browser, admin, advisor, student, rep, classmate, outside_advisor):
    legacy = breakdown(student)
    assert_points(legacy, None, 10)
    assert legacy["totalScore"] == 95
    record(legacy, "after-upgrade-legacy")
    show_my_score(browser, [CATEGORY, "Bonus", "Unavailable", "10"], "after-upgrade-legacy")

    recalculate(advisor, classId=1)
    score = breakdown(student)
    assert_points(score, 13, 10)
    assert_points(score, 3, 3, "Volunteer Service")
    assert_points(breakdown(classmate), 10, 10)
    assert (score["totalScore"], score["bonusScore"], score["classRank"]) == (95, 13, legacy["classRank"])
    record(score, "after-m4")
    show_my_score(browser, [CATEGORY, "Bonus", "13", "10"], "after-m4")

    for actor in (student, rep, outside_advisor):
        breakdown(actor, 5 if actor is not student else 6, status=403)
        check(actor.put(f"{CATEGORIES}/3", data={}), 403)
    assert_points(breakdown(advisor, 5), 13, 10)
    assert_points(breakdown(admin, 5), 13, 10)

    period = check(admin.post("/api/admin/periods", data={
        "name": "CR-6A separate period", "startDate": "2026-09-01", "endDate": "2027-08-31", "scoreMode": "WEIGHTED",
    }))["id"]
    set_period(admin, period)
    try:
        approve(student, rep, advisor, "weighted decimal", 3.19)
        approve(classmate, rep, advisor, "approved zero", 0)
    finally:
        set_period(admin, 1)
    weighted = breakdown(student, period=period)
    assert_points(weighted, 3.19, 3.19)
    assert_points(breakdown(classmate, period=period), 0, 0)
    assert weighted["scoreMode"] == "WEIGHTED" and weighted["totalScore"] == 0.32
    assert breakdown(student) == score

    edit_cap(browser, 7.23)
    assert breakdown(student) == score
    recalculate(advisor, classId=1)
    updated = breakdown(student)
    assert_points(updated, 13, 7.23)
    assert_points(updated, 3, 3, "Volunteer Service")
    assert updated["totalScore"] == 92.23 and breakdown(student, period=period) == weighted
    record(updated, "after-decimal-cap-recalculation")
    show_my_score(browser, [CATEGORY, "Bonus", "13", "7.23"], "after-decimal-cap-recalculation")
    print("CR-6A: legacy upgrade, raw/effective points, exclusions, scope, decimal edit and scoped recalculation passed", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("phase", choices=("baseline", "upgrade"))
    args = parser.parse_args()
    with sync_playwright() as playwright, ExitStack() as cleanup:
        actors = []
        for name in ("admin", "advisor", "student", "rep", "stu1003", "advisor2"):
            actor, _ = session(playwright, name)
            cleanup.callback(actor.dispose)
            actors.append(actor)
        browser = playwright.chromium.launch(channel="chrome", headless=True)
        cleanup.callback(browser.close)
        if args.phase == "baseline":
            capture_baseline(browser, *actors[:5])
        else:
            verify_upgrade(browser, *actors)


if __name__ == "__main__":
    main()
