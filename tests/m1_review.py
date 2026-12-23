"""Exercise M1 in Chrome and through REST against a disposable, seeded MySQL stack."""

import argparse
import base64
import json
import os
import re
from concurrent.futures import ThreadPoolExecutor
from threading import Barrier
from time import monotonic
from urllib.error import HTTPError
from urllib.request import Request, urlopen
from uuid import uuid4

from playwright.sync_api import expect, sync_playwright


BASE = "http://localhost:5173"
PASSWORD = os.environ["CES_TEST_PASSWORD"]
PROOF = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aN1sAAAAASUVORK5CYII="
)


def check(response, status=200):
    assert response.status == status, (response.url, response.status, response.text())
    return response.json()["data"] if status == 200 else response.json()["message"]


def session(playwright, username):
    anonymous = playwright.request.new_context(base_url=BASE)
    token = check(anonymous.post("/api/auth/login", data={"username": username, "password": PASSWORD}))["token"]
    anonymous.dispose()
    return playwright.request.new_context(base_url=BASE, extra_http_headers={"Authorization": f"Bearer {token}"}), token


def browser_login(browser, username):
    context = browser.new_context()
    page = context.new_page()
    page.goto(f"{BASE}/login")
    page.get_by_label("Username").fill(username)
    page.get_by_label("Password").fill(PASSWORD)
    page.get_by_role("button", name="Log in").click()
    page.wait_for_url(f"{BASE}/")
    return context, page


def application_body(title):
    return {"categoryId": 4, "ruleId": 7, "title": title, "claimedPoints": 3, "description": "30 hours of service"}


def draft(owner, title):
    app = check(owner.post("/api/applications", data=application_body(title)))
    file = check(owner.post(f"/api/applications/{app['id']}/attachments", multipart={
        "file": {"name": "proof.png", "mimeType": "image/png", "buffer": PROOF},
    }))
    return app, file["id"]


def detail(actor, app_id, status=200):
    return check(actor.get(f"/api/applications/{app_id}"), status)


def submit(owner, app_id):
    return check(owner.post(f"/api/applications/{app_id}/submit"))


def decide(actor, application, action, status=200, **fields):
    return check(actor.post(f"/api/review/{application['id']}/decision", data={
        "version": application["version"], "action": action, **fields,
    }), status)


def proof(actor, file_id, status):
    response = actor.get(f"/api/attachments/{file_id}")
    assert response.status == status, (response.url, response.status)
    if status == 200:
        assert response.body() == PROOF


def observe(list_page, row, detail_page, label, started):
    timings = {}
    targets = {"list": row.get_by_text(label, exact=True), "detail": detail_page.get_by_text(label, exact=True)}
    while monotonic() - started < 12 and len(timings) < len(targets):
        for name, target in targets.items():
            if name not in timings and target.is_visible():
                timings[name] = monotonic() - started
        list_page.wait_for_timeout(70)
    print(f"{label}: {', '.join(f'{name} {elapsed:.2f}s' for name, elapsed in timings.items())}", flush=True)
    assert len(timings) == len(targets), f"{label} did not reach both open views within 12 seconds: {timings}"


def open_review(page, title):
    page.get_by_role("row").filter(has_text=title).get_by_role("button", name="Review", exact=True).click()
    dialog = page.get_by_role("dialog")
    expect(dialog.get_by_role("button", name="proof.png")).to_be_visible()
    return dialog


def choose(page, label, option):
    page.get_by_role("combobox", name=label).click()
    page.get_by_role("option", name=option, exact=True).click()


def browser_flow(browser, writer, rep_api, advisor_api, tag, refresh_only):
    title = f"{tag} live status"
    app, file_id = draft(writer, title)
    app_id = app["id"]
    student_context, list_page = browser_login(browser, "student")
    list_page.goto(f"{BASE}/applications")
    choose(list_page, "Category", "Volunteer Service")
    search = list_page.get_by_placeholder("Search title")
    search.fill(title)
    search.press("Enter")
    row = list_page.get_by_role("row").filter(has_text=title)
    expect(row.get_by_text("Draft", exact=True)).to_be_visible()
    expect(list_page.get_by_role("row")).to_have_count(2)
    detail_page = student_context.new_page()
    detail_page.goto(f"{BASE}/applications/{app_id}")
    expect(detail_page.get_by_text("Draft", exact=True)).to_be_visible()

    started = monotonic()
    app = submit(writer, app_id)
    observe(list_page, row, detail_page, "Pending class rep", started)
    expect(search).to_have_value(title)
    expect(list_page.get_by_role("combobox", name="Category")).to_have_text("Volunteer Service")
    if refresh_only:
        student_context.close()
        return

    # Hold an older filtered result until the newer filter has successfully rendered.
    held = []
    old_query = re.compile(r"/api/applications/mine\?.*keyword=Missing")
    list_page.route(old_query, lambda route: held.append((route, route.fetch())))
    search.fill("Missing")
    with list_page.expect_request(old_query):
        search.press("Enter")
    search.fill(title)
    search.press("Enter")
    expect(row).to_be_visible()
    assert len(held) == 1
    with list_page.expect_response(old_query):
        held[0][0].fulfill(response=held[0][1])
    list_page.wait_for_timeout(250)
    expect(row).to_be_visible()
    expect(list_page.get_by_role("row")).to_have_count(2)
    list_page.unroute(old_query)
    print("Delayed old filter response did not replace the current list", flush=True)

    rep_context, rep_page = browser_login(browser, "rep")
    rep_page.get_by_role("link", name="Review Queue", exact=True).click()
    dialog = open_review(rep_page, title)
    with rep_page.expect_response(f"**/api/attachments/{file_id}") as saved_proof:
        with rep_page.expect_popup() as proof_tab:
            dialog.get_by_role("button", name="proof.png").click()
    assert saved_proof.value.body() == PROOF
    proof_tab.value.close()
    dialog.get_by_role("button", name="Return", exact=True).click()
    expect(rep_page.get_by_text("Enter a comment before returning or rejecting this application.")).to_be_visible()
    dialog.get_by_label("Comment").fill("Describe the volunteer work")
    started = monotonic()
    dialog.get_by_role("button", name="Return", exact=True).click()
    observe(list_page, row, detail_page, "Returned", started)
    expect(detail_page.get_by_text("Describe the volunteer work", exact=False)).to_be_visible()
    assert detail(writer, app_id)["reviews"][-1]["tier"] == 1

    returned = detail(writer, app_id)
    check(writer.put(f"/api/applications/{app_id}", data={
        **application_body(title), "description": "30 hours confirmed", "version": returned["version"],
    }))
    submit(writer, app_id)
    rep_page.reload()
    dialog = open_review(rep_page, title)
    dialog.get_by_label("Comment").fill("Verified with the sign-in sheet")
    started = monotonic()
    dialog.get_by_role("button", name="Approve", exact=True).click()
    observe(list_page, row, detail_page, "Pending advisor", started)

    advisor_context, advisor_page = browser_login(browser, "advisor")
    advisor_page.get_by_role("link", name="Review Queue", exact=True).click()
    choose(advisor_page, "Class", "2024 Computer Science 2")
    expect(advisor_page.get_by_text(title, exact=True)).to_have_count(0)
    choose(advisor_page, "Class", "2024 Computer Science 1")
    dialog = open_review(advisor_page, title)
    expect(dialog.get_by_text("Verified with the sign-in sheet")).to_be_visible()
    proof(advisor_api, file_id, 200)
    prior_round = detail(advisor_api, app_id)
    dialog.get_by_label("Comment").fill("Clarify the service hours")
    started = monotonic()
    dialog.get_by_role("button", name="Return", exact=True).click()
    observe(list_page, row, detail_page, "Returned", started)

    returned = detail(writer, app_id)
    revised = check(writer.put(f"/api/applications/{app_id}", data={
        **application_body(title), "description": "30 service hours verified", "version": returned["version"],
    }))
    assert revised["reviews"] == returned["reviews"]
    app = submit(writer, app_id)
    decide(rep_api, app, "APPROVE", comment="Hours confirmed on the corrected proof")
    decide(advisor_api, prior_round, "CONFIRM", 409)
    advisor_page.reload()
    dialog = open_review(advisor_page, title)
    expect(dialog.get_by_text("Hours confirmed on the corrected proof")).to_be_visible()
    dialog.get_by_label("Final points").fill("3.25")
    started = monotonic()
    dialog.get_by_role("button", name="Confirm", exact=True).click()
    observe(list_page, row, detail_page, "Approved", started)
    result = detail(writer, app_id)
    assert result["finalPoints"] == 3.25
    assert [(event["tier"], event["action"]) for event in result["reviews"]] == [
        (0, "SUBMIT"), (1, "RETURN"), (0, "SUBMIT"), (1, "APPROVE"),
        (2, "RETURN"), (0, "SUBMIT"), (1, "APPROVE"), (2, "CONFIRM"),
    ]
    assert [event["fromStatus"] for event in result["reviews"] if event["action"] == "SUBMIT"] == [
        "DRAFT", "RETURNED", "RETURNED",
    ]
    assert [event["id"] for event in result["reviews"]] == sorted(event["id"] for event in result["reviews"])
    rep_context.close()
    student_context.close()
    return advisor_context, advisor_page


def already_at_advisor(owner, rep, title):
    application, file_id = draft(owner, title)
    decide(rep, submit(owner, application["id"]), "APPROVE", comment="Proof checked")
    return detail(owner, application["id"]), file_id


def batch_item(app, **fields):
    return {"applicationId": app["id"], "version": app["version"], **fields}


def concurrent_decisions(app, attempts):
    ready = Barrier(len(attempts))

    def send(attempt):
        token, action, comment = attempt
        body = json.dumps({"version": app["version"], "action": action, "comment": comment}).encode()
        request = Request(f"{BASE}/api/review/{app['id']}/decision", data=body, headers={
            "Content-Type": "application/json", "Authorization": f"Bearer {token}",
        })
        ready.wait(timeout=5)
        try:
            with urlopen(request, timeout=10) as response:
                return response.status, action, comment
        except HTTPError as error:
            return error.code, action, comment

    with ThreadPoolExecutor(max_workers=len(attempts)) as pool:
        return list(pool.map(send, attempts))


def rest_and_batch(playwright, advisor_page, writer, rep, rep_token, advisor, tag):
    admin, _ = session(playwright, "admin")
    rep2, _ = session(playwright, "rep2")
    rep3, _ = session(playwright, "rep3")
    advisor2, _ = session(playwright, "advisor2")
    class2, _ = session(playwright, "stu2002")
    class3, _ = session(playwright, "stu3002")

    own_draft, own_file = draft(rep, f"{tag} representative claim")
    own = submit(rep, own_draft["id"])
    assert own["id"] not in {row["id"] for row in check(rep.get("/api/review"))["applications"]}
    decide(rep, own, "APPROVE", 403)
    decide(rep2, own, "APPROVE", 403)
    decide(advisor, own, "CONFIRM", 409)
    decide(admin, own, "APPROVE", 403)
    assert detail(rep, own["id"])["status"] == "PENDING_REP"
    proof(rep, own_file, 200)
    proof(admin, own_file, 200)
    proof(rep2, own_file, 403)

    account_url = "/api/admin/users/7"
    account = {"realName": "Huang Li", "role": "CLASS_REP", "classId": 1, "status": 1}
    check(admin.put(account_url, data=account))
    try:
        other_rep, other_token = session(playwright, "stu1004")
        assert own["id"] in {row["id"] for row in check(other_rep.get("/api/review"))["applications"]}
        proof(other_rep, own_file, 200)
        decide(other_rep, own, "APPROVE")
        assert detail(rep, own["id"])["status"] == "PENDING_ADVISOR"
        assert detail(rep, own["id"])["reviews"][-1]["reviewerName"] == "Huang Li"

        competing, _ = draft(writer, f"{tag} competing decisions")
        competing = submit(writer, competing["id"])
        outcomes = concurrent_decisions(competing, [
            (rep_token, "APPROVE", "Approved by first reviewer"),
            (other_token, "REJECT", "Rejected by second reviewer"),
        ])
        assert sorted(status for status, _, _ in outcomes) == [200, 409], outcomes
        winner = next(outcome for outcome in outcomes if outcome[0] == 200)
        current = detail(writer, competing["id"])
        assert current["version"] == competing["version"] + 1
        assert current["status"] == {"APPROVE": "PENDING_ADVISOR", "REJECT": "REJECTED"}[winner[1]]
        assert len(current["reviews"]) == 2
        assert (current["reviews"][-1]["action"], current["reviews"][-1]["comment"]) == winner[1:]
        print(f"Competing REST decisions: {winner[1]} won, other returned 409, one decision recorded", flush=True)
    finally:
        check(admin.put(account_url, data={**account, "role": "STUDENT"}))

    first, first_file = already_at_advisor(writer, rep, f"{tag} batch first")
    second, _ = already_at_advisor(class2, rep2, f"{tag} batch second")
    foreign, foreign_file = already_at_advisor(class3, rep3, f"{tag} batch outside class")
    detail(advisor2, first["id"], 403)
    detail(advisor, foreign["id"], 403)
    proof(advisor2, first_file, 403)
    proof(advisor, foreign_file, 403)
    detail(rep, first["id"], 403)
    proof(rep, first_file, 403)
    detail(admin, first["id"])
    proof(admin, first_file, 200)
    check(advisor.get("/api/review?classId=3"), 403)
    assert foreign["id"] not in {row["id"] for row in check(advisor.get("/api/review"))["applications"]}
    assert [option["id"] for option in check(advisor2.get("/api/review"))["classes"]] == [3]
    for points in (-0.01, 0.001, 10000, 10.01, "NaN"):
        decide(advisor, first, "CONFIRM", 400, finalPoints=points)
    for action in ("RETURN", "REJECT"):
        decide(advisor, first, action, 400, comment=" \t ")

    cases = [
        (batch_item(second, version=second["version"] - 1), 409),
        (batch_item(second, finalPoints=10.01), 400),
        (batch_item(foreign), 403),
        ({"applicationId": 99999999, "version": 0}, 403),
        (batch_item(first), 400),
        (batch_item(second, finalPoints="NaN"), 400),
    ]
    messages = []
    for item, status in cases:
        message = check(advisor.post("/api/review/batch-confirm", data={
            "items": [batch_item(first, finalPoints=0), item],
        }), status)
        assert message.startswith("Batch item 2:"), message
        messages.append(message)
        assert detail(writer, first["id"]) == first
        assert detail(class2, second["id"]) == second
        assert detail(class3, foreign["id"]) == foreign
    assert messages[2] == messages[3]
    print("Six invalid MySQL batches left statuses, points, versions and audit events unchanged", flush=True)

    advisor_page.reload()
    advisor_page.get_by_role("checkbox", name=f"Select {first['title']}").check()
    advisor_page.get_by_role("spinbutton", name=f"Final points for {first['title']}").fill("0")
    advisor_page.get_by_role("checkbox", name=f"Select {second['title']}").check()
    advisor_page.get_by_role("button", name="Confirm selected (2)").click()
    advisor_page.get_by_role("button", name="Confirm batch").click()
    expect(advisor_page.get_by_text("Confirmed 2 applications")).to_be_visible()
    for owner, before, expected in [(writer, first, 0), (class2, second, 3)]:
        saved = detail(owner, before["id"])
        assert saved["status"] == "APPROVED" and saved["finalPoints"] == expected
        assert saved["version"] == before["version"] + 1
        assert saved["reviews"][:-1] == before["reviews"]
        assert (saved["reviews"][-1]["action"], saved["reviews"][-1]["tier"]) == ("CONFIRM", 2)
    print("Browser confirmed a cross-class batch with zero adjusted points and default claimed points", flush=True)

    rejection, _ = draft(writer, f"{tag} rep rejected")
    rejection = submit(writer, rejection["id"])
    for action in ("RETURN", "REJECT"):
        decide(rep, rejection, action, 400, comment=" ")
    decide(rep, rejection, "REJECT", comment="Wrong certificate")
    decide(advisor2, foreign, "REJECT", comment="Insufficient proof")
    assert detail(writer, rejection["id"])["status"] == "REJECTED"
    assert detail(class3, foreign["id"])["status"] == "REJECTED"
    print("Role, class, tier, evidence, self-review, points, mandatory comments and both rejections passed", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--refresh-only", action="store_true", help="Verify the external submission regression alone")
    args = parser.parse_args()
    with sync_playwright() as playwright:
        writer, _ = session(playwright, "student")
        rep, rep_token = session(playwright, "rep")
        advisor, _ = session(playwright, "advisor")
        browser = playwright.chromium.launch(channel="chrome", headless=True)
        try:
            tag = f"M1 {uuid4().hex[:8]}"
            result = browser_flow(browser, writer, rep, advisor, tag, args.refresh_only)
            if result:
                advisor_context, advisor_page = result
                rest_and_batch(playwright, advisor_page, writer, rep, rep_token, advisor, tag)
                advisor_context.close()
        finally:
            browser.close()


if __name__ == "__main__":
    main()
