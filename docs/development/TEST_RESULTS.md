# Verification guide and results

## Milestone 1 on 2026-12-23

Tested application and regression revision [`0b61694`](https://github.com/samio5/comprehensive-evaluation-system/commit/0b61694) on Windows with Java 21.0.13.1, Spring Boot 3.5.16, MySQL 8.0.46, Node 26.1.0, npm 11.13.0, Python 3.12.4, Playwright 1.66.1 and Chrome 159.0.8154.113. [PR 4](https://github.com/samio5/comprehensive-evaluation-system/pull/4)

| Check | Observed result |
| --- | --- |
| Maven wrapper and H2 | `mvnw.cmd '-DargLine=-Djdk.attach.allowAttachSelf=true' verify` passed. 106 tests, zero failures, errors or skips. Spring Boot JAR packaged. |
| Frontend | `npm.cmd ci --fetch-retries=1`, `npm.cmd run lint` and `npm.cmd run build` passed with the committed lockfile. The main chunk was 585.43 kB minified and still exceeded Vite's 500 kB warning threshold. |
| Disposable MySQL | Created a fresh MySQL 8.0.46 data directory in `%TEMP%`, bound to loopback port 33307. Verified `@@datadir`, `@@port` and `@@version` before loading the existing schema and seed. Counted 13 demo accounts and eight applications after loading. The API used a separate temporary proof directory. |
| Browser review cycle on MySQL | The representative opened protected proof and returned the application with a comment. The owner edited and resubmitted. The advisor filtered by class, saw the representative's decision and returned it again. The owner edited and resubmitted again. After first-tier approval, the advisor confirmed 3.25 points on a claim of 3. The owner's history retained all eight events across both rounds of return and resubmission. |
| REST scope and validation on MySQL | Verified role, class and tier checks for decisions, queues, direct detail and proof. The representative's own claim stayed pending until an administrator assigned a different eligible representative. Verified missing comments, both tiers' rejections, negative, over-precision, malformed, and above-category final points, and a stale decision from an earlier review round. |
| Competing decisions on MySQL | Two same-class representatives submitted different decisions with the same application version. Rejection won, the other request returned 409, and only the winning decision appeared in history. |
| Advisor batches on MySQL | Stale version, category overflow, out-of-class, missing application, duplicate application, and malformed final points each failed with the item identified. The stale, category, scope, missing and duplicate cases exercised rollback after the first item had been processed. Before and after responses for all affected applications matched, including status, version, points and history. The out-of-class and missing-item responses were identical. A browser batch then confirmed one application in each assigned class, using an explicit zero and the default 3 points. |

### Open student application refresh

The [Playwright regression](../../tests/m1_review.py) kept the filtered application list and detail open in Chrome while an independently authenticated REST session submitted the draft. The same regression on the archived M0 frontend at `13f9425` left both pages showing Draft at the 12-second deadline. On M1, both student pages updated automatically. The category and title filters stayed selected, and a deliberately delayed response for an older title filter did not replace the current result.

| Change | List | Detail |
| --- | ---: | ---: |
| External submission | 3.47 s | 4.02 s |
| Representative return | 2.36 s | 2.06 s |
| Representative approval | 3.30 s | 3.03 s |
| Advisor return | 2.03 s | 1.72 s |
| Advisor confirmation | 3.14 s | 2.88 s |

Times are measured from the start of each action to the first observed status. The pages schedule the next request four seconds after the previous one completes. These are local observations on the seeded stack.

To rerun, prepare a fresh disposable stack using the Windows setup below, point the API and Vite to localhost ports 8080 and 5173, and provide the seed's demo password through `CES_TEST_PASSWORD`. From the repository root, run `python tests/m1_review.py` with Playwright 1.66.1 and Chrome. Use `--refresh-only` for the external submission regression. The full suite creates applications and temporarily changes one seeded user's role, so use disposable data.

### M1 AI Usage Log entry

Codex implemented the review API and UI, the scoped proof and detail checks, and the open-page refresh. It wrote and ran the H2 and Playwright regressions, reproduced the M0 stale-page defect, and verified the fix and atomic review against disposable MySQL. Sam clarified that the category maximum governs final points and the rule default suggests the claim. Preserve this entry for the course report alongside the student's own review and later peer testing.

## Historical evidence

[PR 2](https://github.com/samio5/comprehensive-evaluation-system/pull/2) reported 101 backend tests with zero failures, successful lint and build, and 26 successful browser checks against MySQL. The independent run below used a separate set of browser and REST checks.

## Baseline commands for Windows

Run from the directory shown after approved environment setup.

| Directory | Command | Purpose |
| --- | --- | --- |
| backend | `.\mvnw.cmd test` | JUnit, MockMvc and H2 |
| backend | `.\mvnw.cmd verify` | Maven verification |
| backend | `.\mvnw.cmd spring-boot:run` | API on port 8080 |
| frontend | `npm.cmd ci` | Reinstall the committed lockfile |
| frontend | `npm.cmd run lint` | Oxlint |
| frontend | `npm.cmd run build` | Production build |
| frontend | `npm.cmd run dev` | Vite on port 5173 |

Use [README](../../README.md) and an isolated MySQL instance for schema and seed verification. The schema drops student_eval. Verify MySQL ranking queries and local file handling against the real stack. No frontend test or type-check script was identified at audit time.

## Acceptance checks

- Four logins, expired credentials, direct URL/API access, account assignments and cross-class isolation.
- Duplicate submissions, missing proof, invalid file signatures, 5 MB and five-file boundaries, private downloads and edit locks.
- Self-review denial, mandatory return/reject comments, resubmission, stale updates and atomic advisor batches.
- Expected seed totals of 85 and 74, missing base of zero, ties of 1, 2, 2, 4 and true major ranks on filtered rows.
- [Both change requests](CHANGE_REQUESTS.md), export content, empty statistics and reproducible setup.

## Independent baseline on 2026-12-23

Tested commit `6cbce3a` on Windows with Java 21.0.13.1, Spring Boot 3.5.16, MySQL 8.0.46, Node 26.1.0, npm 11.13.0, Python 3.12.4, Playwright 1.66.1 and Chrome 159.0.8154.113. The Maven and npm commands ran from their respective project directories.

| Check | Independent result |
| --- | --- |
| `mvnw.cmd verify` | Passed. 101 tests, zero failures, errors or skips. Spring Boot JAR packaged. |
| `npm.cmd ci`, `npm.cmd run lint`, `npm.cmd run build` | Passed. Vite reported that the minified main chunk exceeded 500 kB. |
| Disposable MySQL setup | Existing schema and seed loaded successfully. The fresh database contained 13 demo accounts and eight applications. |
| Browser authentication | All four roles signed in, saw their role menus and retained their session after reload. Non-admin roles were denied the admin route. A wrong password displayed an inline error. A genuine expired token returned 401, cleared browser storage and redirected to login. |
| Organization, catalog and periods | All five admin pages displayed seeded rows. Major create, edit and delete worked in Chrome. REST checks verified advisor class reassignment, category and rule changes, disabled rule filtering, period activation and conflict responses for deleting a used category or period. |
| Student browser workflow | Created a draft with proof, opened the protected file, filtered by title, edited and submitted. The application list and detail displayed Pending class rep after the submission and showed the history entry. |
| Application REST checks | Verified duplicate rejection, missing proof, stale versions, scope across students and classes, transition history, submitted-state locks and resubmission of the returned seed application. The resubmission is recorded as `SUBMIT` with prior status `RETURNED`. |
| Proof files | Validation rejected a file with a mismatched signature. Exactly 5 MiB succeeded, a larger file returned 400, five files succeeded and a sixth returned 409. Unauthorized downloads returned 401 or 403 according to session and scope. Authorized downloads returned the original bytes. |
| External status refresh | Failed on both list and detail. Kept each page open on a draft, submitted it from a separate authenticated session, and observed the original page for 12 seconds. It still showed Draft. A reload showed Pending class rep. |
| Future dependency compatibility | EasyExcel 4.0.3 passed an XLSX write/read test in a temporary copy of the Spring Boot POM on Java 21. ECharts 6.1.0 rendered an SVG chart under Node 26 in a temporary npm project. |

## Reproducing the Windows environment

1. Start MySQL 8 with `--no-defaults`, a fresh data directory, `--bind-address=127.0.0.1`, `--port=33306` and `--mysqlx=OFF`. Confirm `@@datadir` and `@@port` before loading the schema and seed into that instance. Use the credentials of the disposable instance.
2. Run Maven verification from `backend`. Start the resulting JAR on loopback port 8080 with `DB_URL` pointed at the disposable instance, `UPLOAD_DIR` pointed at a separate temporary directory and a session-specific `JWT_SECRET`. Run the frontend from its npm lockfile on port 5173.
3. Open `http://localhost:5173` in the browser. The Spring CORS configuration accepts that exact frontend origin. A diagnostic request from `http://127.0.0.1:5173` returned 403 with an invalid CORS request. Using the README URL resolved the login failures.
4. Use Python Playwright 1.66.1 in a virtual environment. This run used the installed Chrome channel after the Playwright browser CDN download failed. For the expiration check, a second loopback backend with `jwt.expiration-hours=0` issued the expired token and returned the actual 401 used by the browser check.

The Maven test run uses H2. The independent browser and REST runs used seeded MySQL. The milestone checks cover the December 18–19 baseline against demo data. The later review workflow, calculations, exports, statistics and peer testing remain outside this run.

## AI Usage Log entry

Codex synchronized the baseline and configured the local tools, wrote and ran temporary verification scripts, and recorded results. The checks covered authentication, administrative data, student applications and proof files. Preserve this entry for the course report and add the student's own verification and peer testing when those occur.
