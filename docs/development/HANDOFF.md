# Development handoff

Start with [project status](PROJECT_STATUS.md), [test results](TEST_RESULTS.md), [decisions](DECISIONS.md) and the relevant row of the [master plan](MASTER_PLAN.md). Use [change requests](CHANGE_REQUESTS.md) for acceptance criteria.

## Milestone 1 on 2026-12-23

- Verified that M0 merged into live `main` at `13f9425`. Created `feature/review` from that revision using Sam's existing repository-local author configuration.
- Pushed the tested M1 application and regression revision `0b61694` to `feature/review`. The PR is open against `main` for Sam's review. [PR 4](https://github.com/samio5/comprehensive-evaluation-system/pull/4)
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

M1 covers the review portion of the December 20 work. The coordinating chat owns approval for later milestones. M2 covers base scores and deductions. Calculation, ranking and original MVP verification follow before CR-6A and CR-6B. Excel, statistics and peer testing are still pending.
