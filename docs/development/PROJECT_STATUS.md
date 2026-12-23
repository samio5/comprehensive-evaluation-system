# Project status

Milestone 2 score entry verified and submitted against `main` on 2026-12-23. GitHub records the merge status. Recheck live refs before resuming. [PR 5](https://github.com/samio5/comprehensive-evaluation-system/pull/5)

| Area | Evidence and limitations |
| --- | --- |
| Verified application baseline | [6cbce3a](https://github.com/samio5/comprehensive-evaluation-system/commit/6cbce3a) includes [PR 2](https://github.com/samio5/comprehensive-evaluation-system/pull/2), which merged catalog, admin screens, student applications and attachments |
| Milestone 0 documentation | [PR 3](https://github.com/samio5/comprehensive-evaluation-system/pull/3) merged into `main` at `13f9425` |
| Dec 18–19 | Independently checked on MySQL with four-role browser coverage. M1 fixed and regression-tested the stale status on the open list and detail |
| Design and MVP/Git checkpoints | Student confirmed both completed. Instructor checkpoints and independent software verification are separate |
| Review (M1) | Two-tier queues, protected proof access, decisions, resubmissions, history and atomic batches merged into `main` at `fd45cd3`. Rechecked on M2's disposable MySQL stack. [PR 4](https://github.com/samio5/comprehensive-evaluation-system/pull/4) |
| Score entry (M2) | Manual and Excel base scores, scoped deduction entries and historical listings verified on H2 and MySQL. PR 5 contains the application, regressions and final review fix. [PR 5](https://github.com/samio5/comprehensive-evaluation-system/pull/5) |
| GitHub Actions | **Backend Maven Verify** and **Frontend Lint and Build** passed on `a00b03e`. These checks can be required once the workflow reaches `main`. [Verified run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51392001250) · [Current PR checks](https://github.com/samio5/comprehensive-evaluation-system/pull/5/checks) |
| Calculation and ranking | Design and summary table exist. Calculation, ranking and personal results need implementation and tests |
| CR-6A and CR-6B | Both assigned. Existing supporting structures identified. Acceptance pending |
| Reports and charts | Excel export and statistics outstanding |
| QA and defense | Peer testing has not started. Regression suite, test table, report, slides and rehearsal outstanding |

See [test evidence](TEST_RESULTS.md) and [next steps](HANDOFF.md). Replace stale entries as work is verified.
