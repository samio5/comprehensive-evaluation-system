"""Compare the M4 timeline with the M5 upgrade and verify new events on MySQL."""

import argparse
import json
import os
from contextlib import ExitStack
from pathlib import Path
from uuid import uuid4

from playwright.sync_api import expect, sync_playwright

from m1_review import BASE, application_body, browser_login, check, decide, detail, draft, proof, session, submit
from m3_score_results import capture


EVENTS = [
    (0, "SUBMIT", "DRAFT", "PENDING_REP", None),
    (1, "RETURN", "PENDING_REP", "RETURNED", "Add the signed attendance sheet"),
    (0, "SUBMIT", "RETURNED", "PENDING_REP", None),
    (1, "APPROVE", "PENDING_REP", "PENDING_ADVISOR", "Attendance verified"),
    (2, "RETURN", "PENDING_ADVISOR", "RETURNED", "Clarify the service hours"),
    (0, "SUBMIT", "RETURNED", "PENDING_REP", None),
    (1, "APPROVE", "PENDING_REP", "PENDING_ADVISOR", "Hours verified"),
    (2, "CONFIRM", "PENDING_ADVISOR", "APPROVED", "Final proof verified"),
]
ACTORS = {0: (5, "Zhang Wei"), 1: (4, "Zhou Min"), 2: (2, "Wang Fang")}
LEGACY_KEYS = ("id", "reviewerName", "tier", "action", "fromStatus", "toStatus", "comment", "createdAt")


def chronological(events):
    assert events and all(event["createdAt"] for event in events)
    keys = [(event["createdAt"], event["id"]) for event in events]
    assert keys == sorted(set(keys)), keys


def run_rounds(student, rep, advisor, title):
    app, file_id = draft(student, title)
    app_id = app["id"]
    for tier, action, previous, target, comment in EVENTS:
        history = app["reviews"]
        assert app["status"] == previous
        if action == "SUBMIT":
            if previous == "RETURNED":
                edited = check(student.put(f"/api/applications/{app_id}", data={
                    **application_body(title), "description": history[-1]["comment"], "version": app["version"],
                }))
                assert edited["reviews"] == history
                check(student.delete(f"/api/applications/{app_id}"), 409)
            app = submit(student, app_id)
        else:
            decide(rep if tier == 1 else advisor, app, action, comment=comment)
            app = detail(student, app_id)
        assert app["status"] == target and app["reviews"][:-1] == history
        event = app["reviews"][-1]
        assert (event["tier"], event["action"], event["fromStatus"], event["toStatus"], event["comment"]) == (
            tier, action, previous, target, comment,
        )
    chronological(app["reviews"])
    assert app["finalPoints"] == 3
    return app, file_id


def inspect_browser(browser, app, name, mode):
    context, page = browser_login(browser, "student")
    try:
        page.goto(f"{BASE}/applications/{app['id']}")
        expect(page.get_by_text("Review history", exact=True)).to_be_visible()
        timeline = page.get_by_role("list").filter(has_text="Final proof verified")
        rows = timeline.get_by_role("listitem")
        expect(rows).to_have_count(8)
        if mode == "baseline":
            expect(rows.filter(has_text="Zhang Wei submitted")).to_have_count(3)
        else:
            for index, label in enumerate((
                "Submitted", "Returned for changes", "Resubmitted", "Approved",
                "Returned for changes", "Resubmitted", "Approved", "Final approval",
            )):
                expect(rows.nth(index).get_by_text(label, exact=True)).to_be_visible()
            expect(rows.first.get_by_text("Account #5 · Zhang Wei", exact=False)).to_be_visible()
            expect(rows.nth(4).get_by_text("Pending advisor → Returned", exact=False)).to_be_visible()
            expect(rows.first.locator("time")).to_have_text(app["reviews"][0]["createdAt"].replace("T", " "))
            expect(rows.filter(has_text="(current name)")).to_have_count(8 if mode == "upgrade" else 0)
        capture(page, name)
    finally:
        context.close()


def verify_new(browser, student, rep, advisor, admin, outsider, wrong_rep, wrong_advisor):
    tag = f"M5 audit {uuid4().hex[:8]}"
    app, file_id = run_rounds(student, rep, advisor, tag)
    for event in app["reviews"]:
        actor_id, actor_name = ACTORS[event["tier"]]
        assert (event["reviewerId"], event["reviewerName"], event["reviewerNameRecorded"]) == (
            actor_id, actor_name, True,
        )
    for actor in (outsider, rep, advisor):
        detail(actor, app["id"], 403)
        proof(actor, file_id, 403)
    assert detail(admin, app["id"])["reviews"] == app["reviews"]
    proof(student, file_id, 200)
    check(student.delete(f"/api/applications/{app['id']}"), 409)
    check(admin.delete(f"/api/applications/{app['id']}"), 403)

    for reviewer, tier in ((rep, 1), (advisor, 2)):
        rejected, file_id = draft(student, f"{tag} rejection {tier}")
        app_id = rejected["id"]
        current = submit(student, app_id)
        detail(wrong_rep, app_id, 403)
        proof(wrong_rep, file_id, 403)
        if tier == 2:
            decide(rep, current, "APPROVE")
            current = detail(advisor, app_id)
            detail(wrong_advisor, app_id, 403)
            proof(wrong_advisor, file_id, 403)
        decide(reviewer, current, "REJECT", comment="Certificate could not be verified")
        result = detail(student, app_id)
        assert result["status"] == "REJECTED" and result["reviews"][:-1] == current["reviews"]
        assert result["reviews"][-1]["comment"] == "Certificate could not be verified"
        assert result["reviews"][-1]["tier"] == tier and result["reviews"][-1]["action"] == "REJECT"

    unused, file_id = draft(student, f"{tag} unused draft")
    check(student.delete(f"/api/applications/{unused['id']}"))
    detail(student, unused["id"], 404)
    proof(student, file_id, 404)

    check(admin.put("/api/admin/users/4", data={
        "realName": "Min Zhou", "role": "CLASS_REP", "classId": 1, "status": 0,
    }))
    try:
        assert detail(student, app["id"])["reviews"] == app["reviews"]
        assert detail(student, 1)["reviews"][1]["reviewerName"] == "Min Zhou"
        assert detail(student, 1)["reviews"][1]["reviewerNameRecorded"] is False
        inspect_browser(browser, app, "after-m5-new", "new")
    finally:
        check(admin.put("/api/admin/users/4", data={
            "realName": "Zhou Min", "role": "CLASS_REP", "classId": 1, "status": 1,
        }))
    context, page = browser_login(browser, "stu1003")
    try:
        page.goto(f"{BASE}/applications/{app['id']}")
        expect(page.get_by_text("Review history", exact=True)).to_have_count(0)
        expect(page.get_by_text("This application is not available for your review")).to_be_visible()
        capture(page, "m5-unauthorized-detail")
    finally:
        context.close()
    print("New events: both returns and resubmissions, final approval, both rejections, stable attribution, scope and draft deletion passed.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("phase", choices=("baseline", "upgrade", "fresh"))
    phase = parser.parse_args().phase
    snapshot = Path(os.environ["CES_TEST_EVIDENCE"]) / "before-m5.json"
    with sync_playwright() as playwright, ExitStack() as cleanup:
        actors = []
        for username in ("student", "rep", "advisor", "admin", "stu1003", "rep2", "advisor2"):
            api, _ = session(playwright, username)
            cleanup.callback(api.dispose)
            actors.append(api)
        student = actors[0]
        browser = playwright.chromium.launch(channel="chrome", headless=True)
        cleanup.callback(browser.close)
        seeded = detail(student, 1)["reviews"]
        chronological(seeded)
        assert len(seeded) == 3 and len({event["createdAt"] for event in seeded}) == 1
        if phase == "baseline":
            app, file_id = run_rounds(*actors[:3], "M5 audit baseline")
            snapshot.write_text(json.dumps({"app": app, "seeded": seeded, "file": file_id}, indent=2), encoding="utf-8")
            inspect_browser(browser, app, "before-m5", phase)
            print("M4 already retained eight events and ordered the tied seed history by ID. All submissions had the same label.")
        elif phase == "upgrade":
            before = json.loads(snapshot.read_text(encoding="utf-8"))
            app = detail(student, before["app"]["id"])
            for current, saved in ((app["reviews"], before["app"]["reviews"]), (seeded, before["seeded"])):
                assert [{key: event[key] for key in LEGACY_KEYS} for event in current] == saved
                assert all(event["reviewerId"] == ACTORS[event["tier"]][0] for event in current)
                assert all(event["reviewerNameRecorded"] is False for event in current)
            proof(student, before["file"], 200)
            inspect_browser(browser, app, "after-m5-upgrade", phase)
            print("M5 upgrade: legacy events, timestamps, comments, tied order and proof preserved.")
            verify_new(browser, *actors)
        else:
            verify_new(browser, *actors)


if __name__ == "__main__":
    main()
