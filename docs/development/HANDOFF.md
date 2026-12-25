# Development handoff

Start with [project status](PROJECT_STATUS.md), [test results](TEST_RESULTS.md), [decisions](DECISIONS.md) and the relevant row of the [master plan](MASTER_PLAN.md). Use [change requests](CHANGE_REQUESTS.md) for acceptance criteria.

## Milestone 8 QA closure

- The [P-02 investigation](M8_SCORE_RECALCULATION.md) documents the original publication discrepancy and a successful Chrome and MySQL replay at the M6 revision. The replay published four results and showed 3.25 raw sports points, 3.10 effective points and a total of 88.10. P-01, P-03 and P-04 also passed on the replay. The original recalculation request and response are unavailable, so the cause remains undetermined. M8 is documentation only.
- M7's test-case table, peer pack and maintainer preflight remain on the local `feature/course-testing` branch at `9a1ab1d`. Sam reported completing peer testing. The available task-level evidence covers Sam's guided rehearsal. The graded classmate record still needs a tester designation, session date, per-task observations and any actual reproducible issue records with screenshots. See the [M8 verification record](TEST_RESULTS.md#milestone-8-qa-closure).
- The original demo session and private evidence were preserved. The separate M8 replay services were stopped after testing.

## Milestone 6 on 2026-12-23 and 2026-12-24

- GitHub merged PR 10 into protected `main` at `115e38290c13940858036ffadeabf0e1cff974a0`. The final review cleared 24 files at `231059afca589bfdc884ee2687248ae8ffeb6530`, both required jobs passed and the merge tree matched. [PR 10](https://github.com/samio5/comprehensive-evaluation-system/pull/10) · [M6 CI run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51574368796)

- Started `feature/reports-statistics` from the verified M5 merge at `cb9dcb5`. The local `docs/m5-merge-handoff` branch remains at `1fc5f3d`.
- Advisors and administrators can download the current class or major ranking from **Rankings** or **Export**, and download an individual workbook from the student's score breakdown. For incomplete major publication, class ranking sheets remain available and the individual report marks the major rank unavailable. The individual workbook retains the published item values including raw points where available.
- **Statistics** uses the selected period and available class or major scope. It shows published totals by score range, submitted applications by category and current review progress. [Definitions and verification](TEST_RESULTS.md)
- Deploy over the M5 database with the existing score snapshots. M6 uses the existing EasyExcel and POI dependency setup and adds ECharts 6.1.0 through the frontend lockfile. The [verification record](TEST_RESULTS.md) gives the disposable stack setup and evidence paths.

## Milestone 5 on 2026-12-23

- GitHub merged PR 9 into protected `main` at `cb9dcb5e1a045b4db248d9d884d9d82d2617002e`. The final review cleared 16 files at `7998f5c3eec81ccf5e55aa14926cad53e18c82e4`. **Backend Maven Verify** and **Frontend Lint and Build** passed on that head. The merge tree matched the reviewed head. [PR 9](https://github.com/samio5/comprehensive-evaluation-system/pull/9) · [M5 CI run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51524194653)
- CR-6B extends the application detail timeline. It shows initial submissions, resubmissions, representative and advisor decisions, status changes, comments and times in timestamp and event ID order. New events retain the actor's ID and event-time name. Legacy events retain the actor ID and mark the displayed account name as current.
- Stop the API and apply the [M5 migration](../../sql/migrations/005_review_audit_trail.sql) once on M3 or M4 data. MySQL blocks event updates and deletes and prevents deletion of an application or account referenced by an event. Unsubmitted drafts can still be deleted. Keep foreign key checks enabled and schema privileges separate from the runtime account.
- The verified application revision is `e6842b49242a8e2c0b650985a2b7a27da3920b40`. M5 started from M4's live merge at `2ce2937`. The local `docs/m4-merge-handoff` branch still points to `65d0a3c`. See the [verification record](TEST_RESULTS.md) for the original MVP, upgrade, regressed workflows and screenshot paths.

## Milestone 4 on 2026-12-23

- GitHub merged [PR 8](https://github.com/samio5/comprehensive-evaluation-system/pull/8) into protected `main` at `2ce2937d8d86d9597a92ff5c5fc49be313fd6ac3`. The full 10-file diff was cleared at `9db306c197d5564f70eb5c400a25d55e79d20767`. **Backend Maven Verify** and **Frontend Lint and Build** passed on that head. The M4 verification passed 125 Maven tests and live MySQL and Chrome acceptance. [M4 CI run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51520393642)
- CR-6A uses `eval_category.max_points` as the administrator's category maximum. The MVP's approved-only aggregation and effective cap matched the instructor's calculation. New publications store the raw approved sum alongside effective points in `score_summary.breakdown_json`. **My Score** displays both for each published bonus category. The administrator can enter a maximum to two decimal places.
- Deploy M4 over an M3 database with the existing snapshot columns. Older bonus items show **Unavailable** for raw points and retain their effective points and total. Recalculation publishes the current raw and effective values together. A change to the configured maximum takes effect in the next calculation. See the [verification record](TEST_RESULTS.md) for the example and upgrade evidence.
- Started from synchronized `main` at [`9ba2235`](https://github.com/samio5/comprehensive-evaluation-system/commit/9ba22357a8e2a6e9254731e2b8f3857d34a8a96d). The local M3 handoff branch `docs/m3-merge-handoff` still points to `e82e05b`.

## Milestone 3 on 2026-12-23

- GitHub merged PR 6 from reviewed head `428e61e` into `main` at [`db92c45`](https://github.com/samio5/comprehensive-evaluation-system/commit/db92c45a4b905374789854a2238b39876637f1b1). [PR 6](https://github.com/samio5/comprehensive-evaluation-system/pull/6)
- The independently verified original MVP application and regression revision is [`729e76e8f62ba88df60c98856de69866a21aa3ee`](https://github.com/samio5/comprehensive-evaluation-system/commit/729e76e8f62ba88df60c98856de69866a21aa3ee). It includes the write-scope fix found in review. Java 21 passed 123 H2 tests. Frontend install, lint and build passed. The M3, M2 and M1 REST and four-role Chrome checks passed on fresh MySQL 8.0.46. Both GitHub Actions jobs passed on reviewed head `428e61e`. [Verification record](TEST_RESULTS.md) · [M3 run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51506753512)
- Final confirmation publishes each applicant's scores for the application's period. Decisions, audit entries and result updates share the same transaction. After edits to base scores, deductions or scoring settings, **Rankings → Recalculate** publishes the selected class or the advisor's assigned classes in the selected major. An administrator can publish the whole major. Major ranks require a complete cohort in one score mode and the window query ranks it before advisor rows are filtered. A WEIGHTED period uses one enabled academic base category.
- For an existing M2 database, apply the [additive snapshot migration](../../sql/migrations/003_score_result_snapshot.sql) once. The disposable API, Vite and MySQL listeners were stopped. The corrected run's logs, screenshots and separate proof storage are under `%LOCALAPPDATA%\Temp\ces-m3-scope-fix`.
- CR-6A overlaps with the existing category maximum and the approved MVP's effective bonus cap. CR-6B builds on M1's event history and application detail. Both earlier instructor checkpoints were completed. Peer testing remains pending.

## Milestone 2 on 2026-12-23

- Fast-forwarded local `main` to `fd45cd3` after confirming the M1 merge on GitHub. Published M2 on `feature/score-entry` under Sam's existing repository author identity. GitHub merged M2 at `674fbe9`. [PR 5](https://github.com/samio5/comprehensive-evaluation-system/pull/5)
- Advisors and administrators can save base academic scores, import the scoped workbook and add disciplinary deductions. The active period is selected by default. Imports apply all valid changes in one transaction, require explicit replacement of different saved values and preserve the actor on identical retries. Deductions preserve earlier records.
- The application and regression revision `a00b03e` passed 115 Maven/H2 tests, frontend lint and build, and M2 and M1 browser and REST workflows on disposable MySQL 8. See the [verification record](TEST_RESULTS.md).
- GitHub Actions passed **Backend Maven Verify** and **Frontend Lint and Build** on the final M2 PR head `f4ead91`. [Verified run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51451831023)
- The disposable run used MySQL port 33308 and separate proof storage. The API, Vite and MySQL listeners were stopped. Local verification logs and test uploads are under `%TEMP%\ces-m2-fd45cd3-2a4658bf559e6`.
- Final review caught and fixed a deduction reason validation gap for Unicode whitespace. All 115 Maven/H2 tests and the M2 MySQL REST and Chrome suite passed again. Final review logs and separate proof storage are under `%TEMP%\ces-m2-final-review-6a87316015016`.

## Milestone 1 on 2026-12-23

- Verified that M0 merged into live `main` at `13f9425`. Created `feature/review` from that revision using Sam's existing repository-local author configuration.
- Published the tested M1 application and regression revision `0b61694` on `feature/review`. GitHub merged PR 4 into `main` at `fd45cd3`. [PR 4](https://github.com/samio5/comprehensive-evaluation-system/pull/4)
- Representatives review first-tier applications in their own class. A representative's application stays pending until a different eligible representative reviews it. Advisors review assigned classes, can adjust final points within the current category maximum, and can confirm a batch in one transaction. Reviewer detail and proof access follow the current tier. Owners and administrators can still access their permitted records.
- Maven verification passed 106 H2 tests. A separate disposable MySQL 8 run passed the Chrome and REST workflows, including two returns and resubmissions, competing decisions and failed batch rollback. The open student pages reflected submission and review decisions within 4.02 seconds in the recorded run. [Test results](TEST_RESULTS.md)
- The M1 API, Vite and MySQL listeners were stopped. Verification logs and separate proof storage are under `%TEMP%\ces-m1-4a51d452e3c24c3289b335f1eea32eaf` on the verification machine.

## Milestone 0 on 2026-12-23

- Verified GitHub authentication as `samio5` and confirmed pull and push permissions. Configured Sam's historical author identity in this repository's Git config.
- Fast-forwarded local `main` from `9349ad2` to [`6cbce3a`](https://github.com/samio5/comprehensive-evaluation-system/commit/6cbce3a), matching remote `main`. Verified that the original local documentation files had identical hashes before and after the fast-forward.
- Published the baseline documentation commit `1c95291` on `docs/milestone-0-baseline`. The application revision under test is `6cbce3a`. GitHub records publication and merge state. [PR 3](https://github.com/samio5/comprehensive-evaluation-system/pull/3)
- Verified Windows setup with a fresh MySQL data directory on loopback, separate proof storage and the committed frontend lockfile. Ran 101 Maven tests, lint and build, and independently exercised all four roles in Chrome and REST against MySQL. See the [commands and results](TEST_RESULTS.md).
- The student list and detail stayed on the previous status when a different session submitted the same draft. Both showed the new status after reload. The test results record the reproduction.

## Local tool setup

- Codex user skills were installed from pinned upstream folders. Reload Codex skill discovery in the next session. [Superpowers](https://github.com/obra/superpowers/tree/522986dabe61efd8bee711a6ffe30df679cf6195/skills), [frontend-design](https://github.com/anthropics/skills/tree/719bc4d770751e89b8937629f83a2f87bcdef070/skills/frontend-design), [webapp-testing](https://github.com/anthropics/skills/tree/719bc4d770751e89b8937629f83a2f87bcdef070/skills/webapp-testing), [JaimeJunr frontend-stack router](https://github.com/JaimeJunr/claude-code-frontend-skills/tree/fa8acd9bd304d82ef4da7503bf746636a84dabcb/plugins/frontend-stack/skills/frontend-stack) and [shadcn](https://github.com/shadcn-ui/ui/tree/b37b8de86abf8da35698ac8a0249118959330ed6/skills/shadcn).
- The JaimeJunr router is installed as a standalone Codex skill. The upstream marketplace bundle targets Claude Code and was left out of this setup.
- Playwright 1.66.1, verification scripts and logs are in the temporary environment under `%TEMP%\ces-m0-6cbce3a`. The disposable database and application processes were shut down after verification. EasyExcel and ECharts were exercised in isolated compatibility probes for later milestones.

## Approval boundary

The coordinating chat authorized M8 QA closure and publication. M7 owns the course test-case table and classmate record.
