# Development handoff

Start with [project status](PROJECT_STATUS.md), [test results](TEST_RESULTS.md), [decisions](DECISIONS.md) and the relevant row of the [master plan](MASTER_PLAN.md). Use [change requests](CHANGE_REQUESTS.md) for acceptance criteria.

## Milestone 2 on 2026-12-23

- Fast-forwarded local `main` to `fd45cd3` after confirming the M1 merge on GitHub. Published M2 on `feature/score-entry` under Sam's existing repository author identity. GitHub records the merge status. [PR 5](https://github.com/samio5/comprehensive-evaluation-system/pull/5)
- Advisors and administrators can save base academic scores, import the scoped workbook and add disciplinary deductions. The active period is selected by default. Imports apply all valid changes in one transaction, require explicit replacement of different saved values and preserve the actor on identical retries. Deductions preserve earlier records.
- The application and regression revision `a00b03e` passed 115 Maven/H2 tests, frontend lint and build, and M2 and M1 browser and REST workflows on disposable MySQL 8. See the [verification record](TEST_RESULTS.md).
- GitHub Actions passed **Backend Maven Verify** and **Frontend Lint and Build** on PR head `a00b03e`. GitHub publishes results for the current PR head in the Checks tab. [Verified run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51392001250) · [Current PR checks](https://github.com/samio5/comprehensive-evaluation-system/pull/5/checks)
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

M1 and M2 cover the December 20 review and score-entry work. The coordinating chat owns approval for later milestones. M3 covers calculation, ranking and original MVP verification. CR-6A, CR-6B, Excel reporting exports, statistics and peer testing remain pending.
