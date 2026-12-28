# Verification guide and results

## Windows local application submission on 2026-12-28

The API logged a `BadSqlGrammarException` wrapping MySQL's `Unknown column 'reviewer_name' in 'field list'`. The draft response queried review history after inserting the draft. The old API returned HTTP 500, and the browser stopped before uploading proof or submitting for review. Chrome reproduced the failure against an M4 schema on disposable MySQL 8.0.46. The failed request left a draft with zero attachments.

With draft creation and editing transactional, a repeated failing create left no draft and a failing edit preserved the seeded title and version. Applying the existing M5 migration preserved all 14 review records in the disposable database. Chrome reopened the draft left by the old API, saved a new draft, uploaded and downloaded a synthetic JPEG byte for byte, and verified a submission audit event. On a fresh current schema, Chrome also verified that a new application with a JPEG could be submitted in one click. Java 21 passed 133 Maven tests.

After the operator upgraded and restarted the original local instance, read-only API checks confirmed that the original draft was accessible and that a separate submission had one attachment and an attributed review event. These checks were maintainer verification.

## Milestone 8 QA closure

The [P-02 investigation](M8_SCORE_RECALCULATION.md) records the original December 24 demo and the disposable replay on application revision `115e38290c13940858036ffadeabf0e1cff974a0`.

| Evidence | Result |
| --- | --- |
| M7 Codex preflight | All four tasks passed on an independent seed before Sam's guided rehearsal. The course cases, peer pack and full M7 preflight record are on local `feature/course-testing` at `9a1ab1d`. |
| Sam's guided rehearsal | P-01 screenshots corroborated the 3.25 award. The five-event timeline was unconfirmed for this run. The P-02 cap saved at 3.10 and the prior total stayed at 88.25. In P-03 both workbooks matched Rankings at rank 1 and total 88.25. Statistics showed one published result, six submitted and three closed. Sam confirmed both P-04 access denials. |
| M8 Codex replay | On fresh MySQL 8 and Chrome, P-01 passed with five attributed review events. The P-02 recalculation returned HTTP 200 and published four results. Raw sports points remained 3.25, effective points were 3.10 and the total was 88.10. P-03 Rankings and both workbooks agreed at rank 2 and total 88.10. Statistics showed four published, six submitted and three closed. Both P-04 denials passed. The Maven wrapper passed 133 tests, and frontend lockfile install, lint and build passed with the existing Vite chunk warning. |
| Classmate session | Sam reported completing peer testing. The graded record still needs the classmate designation, session date, task outcomes attributable to that tester, and any actual reproducible findings and their screenshot or Git issue references. |

The original cap change was recorded in MySQL. No subsequent score-summary writes appeared in the available binary log at inspection. The original HTTP request and response are unavailable. The fresh replay succeeded, so M8 records the discrepancy and retest without a product patch. The reviewed materials established no other reproducible M7 defect.

### M8 AI Usage Log entry

Codex reviewed the guided rehearsal and inspected the original API state and MySQL change history using read-only checks. It adapted the browser harness to capture recalculation feedback, the published score, ranking and workbook values on a fresh seed. During replay setup, the alternate origin was rejected by CORS. Correcting the temporary test proxy let the replay run. Codex recorded that the original cause was undetermined, separated the maintainer results from Sam's peer-session report and prepared the QA documentation for GitHub.

## Milestone 6 on 2026-12-23 and 2026-12-24

- **Score distribution.** The denominator is the number of current students and class representatives with a published score snapshot in the selected period and scope. It includes disabled login accounts in the current roster. Buckets are below 0, 0 to below 60, 60 to below 70, 70 to below 80, 80 to below 90, 90 to below 100 and 100 or higher. The chart shows students per bucket.
- **Applications by category and review progress.** Both charts use the same submitted applications as their denominator. Each application counts once by its category and current status after excluding drafts. Progress shows pending representative, pending advisor, returned, approved and rejected. Approved and rejected count as closed. Returned applications await resubmission. Disabled categories retain their historical submissions. Access uses the applicant's current class.
- **Excel.** Ranking workbooks use the same ordered rows and available ranks as Rankings. Individual workbooks use the same score snapshot as Score Breakdown. The export includes the period, numeric totals and ranks and the published breakdown, including raw and effective points and unavailable legacy values.

| Check | Observed result |
| --- | --- |
| Java 21 and Maven wrapper | 133 H2 tests passed, including six M6 cases for direct endpoint access, rank ties and gaps, unavailable periods and ranks, numeric workbook cells, current and legacy snapshots, and submitted counts by status, period and scope. |
| Frontend dependencies and build | Node 26.1.0 and npm 11.13.0 completed lockfile install, lint and build. ECharts 6.1.0 loads on the Statistics route. Vite reported a 605.76 kB main chunk against its 500 kB threshold. The statistics chunk was 496.42 kB. Excel export uses Apache POI 6.0.1 from the existing EasyExcel 4.0.3 setup. |
| Disposable MySQL 8.0.46 | Verified `@@datadir`, `@@port` and `@@version` before loading `sql/schema.sql` on loopback port 33312. Seed had 13 users, eight applications and zero published summaries. The Java 21.0.13.1 API used a separate proof directory. |
| REST and workbook inspection | Advisor class ranks were 1, 2, 2 and 4. The full major calculation yielded visible ranks 2, 3, 3 and 7. Numeric workbook fields matched the published API. An edited base score stayed out of the reports until recalculation. The advisor's four published scores appeared in buckets 70 to below 80 and 80 to below 90 with counts 1 and 3. The five submitted applications produced category counts 1, 1, 1 and 2, and one of each review status. Admin all-class statistics counted ten results and seven submissions. |
| Chrome and Playwright | Chrome 159.0.8154.113 with Playwright 1.66.1 rendered the ECharts SVGs, including at 390 px. It showed loading, unpublished and empty selections, handled an intercepted request failure and retried, and denied both staff routes to students and class representatives. Class and major browser downloads matched every displayed ranking cell. The individual browser download matched the displayed student's published total and breakdown values. |
| Existing review and score regressions | On a separately reseeded disposable database, M3 scoring and rank publication, M2 scoped workbook import and deduction entry, M1 tiered review and concurrent decisions, and M5 audit attribution and ordering passed. The M4 cap regression published raw 13 and effective 10, then raw 13 and effective 7.23 after recalculation. The pending claim stayed excluded and the approval histories stayed intact. |

To reproduce M6, prepare the disposable Windows stack below, set `CES_TEST_PASSWORD` to the seed demo password and set `CES_TEST_EVIDENCE` to an existing output directory. From a fresh seed run `python -B tests/m6_reporting.py`. The script changes the advisor's assigned classes, creates a period, edits base scores and publishes results. For the existing regressions, verify and freshly seed again, then follow the M5 fresh-run commands below. The cap rerun used the M5 cap regression from `%LOCALAPPDATA%\Temp\ces-m5-audit\m5-cap-regression.py`.

Local logs, workbooks, screenshots and separate proof storage are under `%LOCALAPPDATA%\Temp\ces-m6-24baa43bfb`. The `evidence` directory contains `m6-class.xlsx`, `m6-major.xlsx`, `m6-student.xlsx` and the advisor, admin, mobile, export and student screenshots. Peer testing and large-roster performance tests remain pending.

### M6 AI Usage Log entry

Codex implemented the staff reports and statistics, shared filters, queries, workbook formatting and test coverage. During verification, Codex corrected the download header and test fixtures and made the mobile score labels legible after inspecting Chrome screenshots. Sam authorized the milestone and PR workflow. Course test-case documentation and genuine peer testing are pending for M7.

## Milestone 5 on 2026-12-23

The before evidence starts with the verified original MVP [`729e76e8f62ba88df60c98856de69866a21aa3ee`](https://github.com/samio5/comprehensive-evaluation-system/commit/729e76e8f62ba88df60c98856de69866a21aa3ee). Its review service already appended submission and review events in the decision transaction. The application detail already read timestamp and ID order, checked access before loading history, and showed actor name, action, time and comments. M4 merge [`2ce2937`](https://github.com/samio5/comprehensive-evaluation-system/commit/2ce2937d8d86d9597a92ff5c5fc49be313fd6ac3) carried that behavior forward. The M5 application and regression revision is `e6842b49242a8e2c0b650985a2b7a27da3920b40`.

| Check | Observed result |
| --- | --- |
| M4 before run | Archived M4 recorded all eight events across two return and resubmission rounds and final approval. All three student actions showed **submitted**. The three seeded events at the same timestamp came back in increasing ID order. In a rolled-back SQL transaction, a direct update changed an event and deleting the application cascaded to all three records. |
| Populated upgrade | Confirmed the data directory, loopback port 33311 and MySQL 8.0.46 before loading M4. Stopped M4, applied the [M5 migration](../../sql/migrations/005_review_audit_trail.sql) and compared exports of all original fields. All 22 rows matched byte for byte. All 22 event-time name fields remained null. Chrome showed the same application and proof with distinct submission labels, tiers, status transitions and seconds. |
| New events on upgraded and fresh databases | Chrome and REST verified two returns and resubmissions, final approval, rejection at both tiers, actor ID and name, time, tier, action, statuses, comments and preservation of all earlier events. Renaming and disabling the representative left new events unchanged. Legacy events displayed the current name with its label and retained the actor ID. |
| Access and deletion | REST denied detail and proof reads outside ownership, class or review tier. Chrome showed the denied detail page. The owner could delete an unsubmitted draft with proof. Deleting a returned or approved application was denied. H2 also checked that a draft marked as such in the database with existing review history retained its evidence and events after the request returned 409. |
| Database enforcement | Both upgraded and fresh MySQL returned 1644 for event UPDATE and DELETE, and 1451 for deletion through the application and actor foreign keys. The actor probe used an account referenced only by its audit event. The fresh install verified loopback port 33312 and its separate data directory before running the destructive schema script. Each instance had its own proof directory. |
| Maven and frontend | Java 21.0.13.1 Maven wrapper `verify` ran 127 H2 tests with zero failures, errors or skips, including a timestamp-first fixture with an ID tie-break. Node 26.1.0 lockfile install, lint and build passed. After PR review adjusted the card layout, frontend lint and build passed again. The final production bundle warning was 601.85 kB against the 500 kB threshold. |
| Fresh MySQL regressions | M1 competing decisions produced one winning record and a 409 for the loser. Six invalid batches preserved all prior events, statuses, versions and points. Open pages reflected submission in 3.34 seconds for the list and 4.02 seconds for detail. The M2 import and scope suite passed. M3 confirmed score publication, advisor scope, ranking ties and failed multi-period batch rollback, including earlier decisions, audit events and score summaries. |
| M4 cap regression | In a separate period, approved awards of 6, 4 and 3 published 13 raw and 10 effective points in REST and Chrome. A pending claim stayed excluded. The Chrome cap edit to 7.23 left the published score intact until recalculation. The new publication showed 13 raw and 7.23 effective points. The three approval histories matched their pre-calculation values. |
| Final PR review and CI | The final review cleared the 16-file diff after the card alignment fix. Both required CI jobs passed on reviewed head `7998f5c`. The merge at `cb9dcb5` matched the reviewed tree. [PR 9](https://github.com/samio5/comprehensive-evaluation-system/pull/9) · [M5 CI run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51524194653) |

To repeat the comparison, set `CES_TEST_PASSWORD` to the seed demo password and `CES_TEST_EVIDENCE` to an existing output directory. Run `python -B tests/m5_review_audit.py baseline` against the M4 app on the disposable M4 database. Stop that app, apply the M5 migration, then run `python -B tests/m5_review_audit.py upgrade` against M5 using the same database and proof directory. On fresh M5 schema and seed, run `python -B tests/m3_score_results.py`, `python -B tests/m2_score_entry.py`, `python -B tests/m1_review.py` and `python -B tests/m5_review_audit.py fresh` in order from the repository root. The suites write disposable test data.

Screenshots and logs are under `%LOCALAPPDATA%\Temp\ces-m5-audit`. The `evidence` directory contains `before-m5.png`, `after-m5-upgrade.png`, `after-m5-new.png`, `m5-unauthorized-detail.png`, paired event exports, and `mysql-guards-33311.txt` and `mysql-guards-33312.txt`. Browser verification used Playwright 1.66.1 and Chrome 159.0.8154.113.

Legacy event-time names and times finer than the stored seconds cannot be recovered. Draft edits, proof revisions and absent comments are outside the recorded status events. MySQL enforcement covers row writes and parent deletes with foreign key checks enabled. Schema administration, disabling integrity checks and authorizing direct inserts remain database operations. Keep schema privileges out of the runtime account.

### M5 AI Usage Log entry

Codex compared the approved change request with M1 and the original MVP, reproduced the editable rows and cascading deletion on a disposable M4 database, and implemented the migration, restricted mapper, draft deletion guard, attribution snapshot and timeline changes. It also matched edit versions to the loaded row before optimistic locking so a stale editable status cannot be saved with a newer supplied version. Codex wrote and ran the H2, SQL and Chrome/REST regressions and corrected a JSON assertion and a browser access-denial locator. PR review found that long histories stretched the details card, so Codex adjusted its alignment. Sam authorized this milestone and its PR workflow. Peer testing remains pending.

## Milestone 4 on 2026-12-23

The before build used synchronized `main` at [`9ba2235`](https://github.com/samio5/comprehensive-evaluation-system/commit/9ba22357a8e2a6e9254731e2b8f3857d34a8a96d). The M4 application and H2 regression revision was `f7c77ef525881753cff60e8cfca6b13745be8254`. The run used Java 21.0.13.1, MySQL 8.0.46, Playwright 1.66.1 and Chrome 159.0.8154.113.

| Check | Observed result |
| --- | --- |
| MVP overlap | The existing administrator maximum, `eval_category.max_points`, implements the instructor's `max_score` field. The existing query and calculator already sum approved final points per student, period and category and apply the cap before weights. With 6, 4 and 3 final points and a cap of 10, the MVP showed effective 10 and a total of 95.00. The raw sum was absent from its API, UI and stored item. |
| Existing MySQL database | Upgraded the API and UI over the same database. The older item showed raw points as **Unavailable** and kept effective 10, total 95.00 and class rank 2. After recalculation the sports category showed raw 13 and effective 10. The volunteer category independently showed raw and effective 3. The total and rank remained 95.00 and 2. The existing snapshot JSON column stores both values together for newly published scores. M3 databases need no further schema change. |
| REST and Chrome acceptance | Checked below cap, exactly at cap, above cap, an approved zero, decimal final points, separate students, categories and periods, and excluded pending, returned and rejected claims. The weighted-period decimal award of 3.19 contributed 0.319 and produced 0.32 after rounding. Student, representative and out-of-scope advisor reads were denied. Admin and assigned advisor drill-down succeeded. After the administrator entered 7.23 in Chrome, REST still returned the preceding snapshot until recalculation. The recalculated sports row showed raw 13 and effective 7.23, and the total became 92.23. The other period's snapshot stayed intact. |
| Maven wrapper and H2 | `mvnw.cmd -B -ntp '-DargLine=-Djdk.attach.allowAttachSelf=true' verify` passed 125 tests with zero failures, errors or skips. H2 also checked non-approved fixture rows with stored final points, historical snapshot rows after live inputs changed, and API cap precision validation. |
| Frontend | `npm.cmd ci --fetch-retries=1`, `npm.cmd run lint` and `npm.cmd run build` passed. Vite warned that the 601.44 kB minified main chunk exceeded 500 kB. |
| Fresh MySQL and regressions | Confirmed loopback port 33310, MySQL 8.0.46 and the fresh disposable `@@datadir` before loading schema or seed. Used a second database with the same schema and seed and separate proof storage for the M1–M3 suites. REST and Chrome passed, including rank ties, advisor publication scope, multi-period approval and rollback, score import, and review. Open M1 pages reflected submission in 3.48 seconds for the list and 4.03 seconds for the detail. |
| Final PR review and CI | The final review cleared ten files at `9db306c197d5564f70eb5c400a25d55e79d20767`. **Backend Maven Verify** and **Frontend Lint and Build** passed on that head. GitHub merged into `main` at [`2ce2937`](https://github.com/samio5/comprehensive-evaluation-system/commit/2ce2937d8d86d9597a92ff5c5fc49be313fd6ac3). [PR 8](https://github.com/samio5/comprehensive-evaluation-system/pull/8) · [M4 CI run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51520393642) |

To reproduce the upgrade, use a fresh disposable stack and run `python -B tests/m4_category_cap.py baseline` against the baseline application. Then deploy M4 against that same database and proof directory and run `python -B tests/m4_category_cap.py upgrade`. Set `CES_TEST_PASSWORD` to the seed demo password and point `CES_TEST_EVIDENCE` to an existing output directory to capture screenshots and JSON. For the existing M1–M3 suites, use a separate fresh database and run the commands in the M3 record below. Both M4 phases write test data.

The disposable API, Vite and MySQL listeners were stopped after verification. Local logs, SQL query results, before and after JSON, and isolated proof directories are under `%LOCALAPPDATA%\Temp\ces-m4-cr-6a`. The `evidence` directory contains `before-m4.png`, `after-upgrade-legacy.png`, `after-m4.png`, `admin-decimal-cap.png` and `after-decimal-cap-recalculation.png`.

Bonus categories appear in the breakdown when they have published approved points, including an explicit approved zero. An older snapshot can provide raw values only after recalculation from the inputs then available. Peer testing remains pending.

### M4 AI Usage Log entry

Codex compared the instructor request with the original MVP, extended the Java snapshot and React breakdown, and wrote the H2 and Playwright checks. The before run confirmed that the MVP had already capped 13 points at 10. The upgrade check confirmed that an older snapshot kept its score and rank while displaying the missing raw value. Code inspection identified that the administrator form's half-point step prevented entry of values such as 7.23. Codex aligned the browser and API with the database's two-decimal precision and verified the edit before and after recalculation. Sam authorized implementation and PR review. Peer testing remains pending.

## Milestone 3 on 2026-12-23

Original MVP application and regression revision [`729e76e8f62ba88df60c98856de69866a21aa3ee`](https://github.com/samio5/comprehensive-evaluation-system/commit/729e76e8f62ba88df60c98856de69866a21aa3ee) was reverified on Windows before either instructor change. Tools were Java 21.0.13.1, Spring Boot 3.5.16, MySQL 8.0.46, Node 26.1.0, npm 11.13.0, Python 3.12.4, Playwright 1.66.1 and Chrome 159.0.8154.113. GitHub merged PR 6 at `db92c45` from reviewed head `428e61e`. [PR 6](https://github.com/samio5/comprehensive-evaluation-system/pull/6)

The initial run on [`520e187`](https://github.com/samio5/comprehensive-evaluation-system/commit/520e187f9ae7b8235643b61a30da8a8c6fdcf478) passed 120 H2 tests plus the local suites. Review found that advisor recalculation published other classes' scores within the same major. Its M3 test expected that cross-class write. The corrected run asserts write scope separately from ranking visibility. Initial logs and screenshots remain available under `%LOCALAPPDATA%\Temp\ces-m3-calculation`.

| Check | Observed result |
| --- | --- |
| Maven wrapper and H2 | `mvnw.cmd -B -ntp '-DargLine=-Djdk.attach.allowAttachSelf=true' verify` passed all 123 tests with zero failures, errors or skips. Packaged the Spring Boot JAR. Added snapshot row comparisons for class and major requests, single confirmation and multi-period batches. Verified that incomplete or mixed-mode major snapshots do not produce a major rank. |
| Frontend | `npm.cmd ci --fetch-retries=1`, `npm.cmd run lint` and `npm.cmd run build` passed. Vite warned that the 601.30 kB minified main chunk exceeded 500 kB. |
| Disposable MySQL and upgrade | Confirmed `@@datadir`, loopback port 33309 and version 8.0.46 before loading the schema and seed. Verified 13 demo users, 10 base scores and eight applications. The JAR used dedicated proof storage. In a separate temporary database on the same instance, the M3 migration added the two snapshot columns and retained the 10 base scores and eight applications from M2. |
| MySQL result and scope checks | Seed totals were **85.00** and **74.00**. Verified zero missing base, approved-only bonus, both calculation modes, capped unweighted deductions and access denials. Advisor on-demand recalculation for both a class and a major preserved the unassigned class's published scores even after its saved base score changed. With all classes published, real window SQL gave class ranks **1, 2, 2, 4** and advisor-visible major ranks **1, 3, 3, 5** after filtering. |
| MySQL calculation and review transactions | Single approval and a successful multi-period batch preserved the unassigned class's published scores. A stale item and a forced calculation error each rolled back the batch across both periods, including decisions, audit records and summaries. Retries succeeded after correcting the errors. Two-decimal published totals reflected the stored snapshot until recalculation after score and deduction edits. |
| Chrome | Students and representatives saw their own breakdown and class ranking with no classmate drill-down. Advisors filtered by period, class and major, recalculated and opened an assigned student's breakdown. A direct out-of-scope drill-down displayed a denial. The administrator opened a breakdown in another major. |
| M2 regression on MySQL | REST role and validation checks, atomic workbook import, retry, explicit replacement and concurrent import passed. Advisor and administrator manual scoring, template, import and deduction workflows passed in Chrome. |
| M1 regression on MySQL | Both return and resubmission rounds, scoped proof, validation, competing decisions, six invalid batches and cross-class batch confirmation passed. The open student list and detail reflected submission within 3.31 and 4.03 seconds, respectively. |
| GitHub Actions | **Backend Maven Verify** and **Frontend Lint and Build** passed on reviewed head `428e61e`. [M3 run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51506753512) |

To reproduce, prepare the disposable stack below using port 33309. Supply the seed demo password as `CES_TEST_PASSWORD`. Run `python -B tests/m3_score_results.py`, `python -B tests/m2_score_entry.py` and `python -B tests/m1_review.py` in that order from the repository root. Use a fresh seed for repeats. `CES_TEST_EVIDENCE` optionally points to an existing screenshot directory. Local logs, screenshots and separate proof files from the corrected run are under `%LOCALAPPDATA%\Temp\ces-m3-scope-fix`.

### Change-request baseline and verification limits

- **CR-6A.** Category administration and the advisor's per-application maximum predate M3. The approved MVP caps accumulated bonus points per student, category and period. The personal snapshot contains effective item points. Showing raw and effective points together and verifying change acceptance are M4 work.
- **CR-6B.** M1 already stores and displays submission, resubmission and both tiers' decisions. The review record's application foreign key still cascades on parent deletion. Immutability acceptance, including deletion and timestamp ties, remains M5 work.
- The design and MVP/Git instructor checkpoints were previously completed. This record covers independent software verification on demo data. Peer testing and large-roster performance testing remain pending.

### M3 AI Usage Log entry

Codex implemented the Java calculation and rank queries, transaction integration, React results screens, and H2, MySQL and Chrome checks. Sam resolved the deduction-rule discrepancy by confirming that each category is capped and its applied deduction is subtracted at full value in both modes. During initial verification, Codex corrected a browser locator that matched the ranking table before navigation finished. During review, Codex identified advisor-initiated writes to unassigned classes, restricted the write queries, added regressions for each calculation path, and reran the complete disposable MySQL suite. Sam's approval and peer testing remain pending.

## Milestone 2 on 2026-12-23

Application and regression revision [`a00b03e`](https://github.com/samio5/comprehensive-evaluation-system/commit/a00b03e) was tested on Windows with Java 21.0.13.1, MySQL 8.0.46, Node 26.1.0, npm 11.13.0, Python 3.12.4, Playwright 1.66.1 and Chrome 159.0.8154.113. [PR 5](https://github.com/samio5/comprehensive-evaluation-system/pull/5)

| Check | Observed result |
| --- | --- |
| Local Maven wrapper and H2 | `mvnw.cmd -B -ntp '-DargLine=-Djdk.attach.allowAttachSelf=true' verify` passed. 115 tests, zero failures, errors or skips. Packaged the Spring Boot JAR. Nine new tests covered staff roles and class scope, existing and missing scores, explicit zero, per-period persistence, edits, workbook validation and retry, and deduction history and actor. |
| Local frontend | `npm.cmd ci --fetch-retries=1`, `npm.cmd run lint` and `npm.cmd run build` passed with the committed lockfile. The main chunk was 595.08 kB minified and exceeded Vite's 500 kB warning threshold. |
| Disposable MySQL | Verified `@@datadir`, `@@port` and `@@version` on a fresh MySQL 8.0.46 instance bound to loopback port 33308 before loading the schema and seed. The seed contained 13 users, 10 base scores and one deduction. The JAR used a separate temporary proof directory. |
| MySQL REST | Verified class and role denials for direct roster, template, score, import and deduction calls. Verified range and precision errors, cross-class rows, unknown student numbers, duplicates and malformed workbooks. A rejected import left the roster unchanged. A corrected import saved, a repeated import was unchanged, and replacing a different score required explicit selection. Of two simultaneous imports with different values and replacement disabled, one saved and the other reported its conflicting row. |
| MySQL Chrome | Advisor saved a decimal score, kept a separate period at zero, downloaded the scoped workbook, saw a row error, retried with a corrected file and recorded a deduction. Administrator imported scores and recorded a deduction for a class outside the first advisor's assignments. Student and class representative direct routes showed the 403 page. |
| M1 regression on MySQL | The existing regression passed including protected proof access, both levels of return and resubmission, competing decisions, rollback for six invalid batches and cross-class confirmation. Open student pages reflected external submission within 4.03 seconds in this run. |
| GitHub Actions | The workflow passed actionlint 1.7.12 locally. On PR head `a00b03eef3b7b139327bd1c3dd0c54be6bdbe248`, GitHub run 51392001250 completed successfully. **Backend Maven Verify** ran the wrapper on Java 21 and **Frontend Lint and Build** ran clean install, lint and production build on Linux. [Verified run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51392001250) · [Current PR checks](https://github.com/samio5/comprehensive-evaluation-system/pull/5/checks) |

The workbook uses EasyExcel 4.0.3 with its Apache POI dependency pinned to 6.0.1. H2 and live MySQL runs covered workbook reads and writes on Java 21. Staff can select an existing period for entry. Deduction corrections need a separate approved workflow. Calculations, rankings, reporting exports and peer testing remain pending.

To reproduce, prepare the disposable stack below and substitute MySQL port 33308. With the seed's demo password in `CES_TEST_PASSWORD`, run `python -B tests/m2_score_entry.py` followed by `python -B tests/m1_review.py` from the repository root. Both suites make persistent changes in the disposable instance. Use a fresh seed for repeat M2 runs.

### M2 final review on 2026-12-23

A focused test reproduced a 200 response for a deduction reason consisting of an em space. The validation fix requires a non-whitespace character using the Unicode whitespace rules. The full Maven wrapper run passed all 115 H2 tests. The M2 REST and Chrome suite passed on a fresh MySQL 8.0.46 instance, including the new direct API check for a whitespace-only reason. The MySQL data directory, port and version were confirmed before loading the schema and seed. The API used separate proof storage. [Final PR checks](https://github.com/samio5/comprehensive-evaluation-system/pull/5/checks)

### M2 AI Usage Log entry

Codex implemented the scoped Java APIs, workbook validation and atomic import, React score and deduction screens, tests and GitHub Actions workflow. During verification it corrected row-error assertions, a workbook fixture's XML namespace, and browser locators that matched the unsaved badge or looked for a portaled option inside the dialog. In final review, Codex reproduced and fixed Unicode-whitespace deduction validation, then reran the tests on Java 21, disposable MySQL and Chrome. Sam's independent review and peer testing remain pending.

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
