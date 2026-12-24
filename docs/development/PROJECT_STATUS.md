# Project status

Milestone 3 was independently verified and pushed on 2026-12-23. Its PR is open for Sam's review. The verified original MVP application and regression revision is [`520e187f9ae7b8235643b61a30da8a8c6fdcf478`](https://github.com/samio5/comprehensive-evaluation-system/commit/520e187f9ae7b8235643b61a30da8a8c6fdcf478). [PR 6](https://github.com/samio5/comprehensive-evaluation-system/pull/6)

| Area | Evidence and limitations |
| --- | --- |
| Verified application baseline | [6cbce3a](https://github.com/samio5/comprehensive-evaluation-system/commit/6cbce3a) includes [PR 2](https://github.com/samio5/comprehensive-evaluation-system/pull/2), which merged catalog, admin screens, student applications and attachments |
| Milestone 0 documentation | [PR 3](https://github.com/samio5/comprehensive-evaluation-system/pull/3) merged into `main` at `13f9425` |
| Dec 18–19 | Independently checked on MySQL with four-role browser coverage. M1 fixed and regression-tested the stale status on the open list and detail |
| Design and MVP/Git checkpoints | Student confirmed both completed. Instructor checkpoints and independent software verification are separate |
| Review (M1) | Two-tier queues, protected proof access, decisions, resubmissions, history and atomic batches merged into `main` at `fd45cd3`. Rechecked on M2's disposable MySQL stack. [PR 4](https://github.com/samio5/comprehensive-evaluation-system/pull/4) |
| Score entry (M2) | Manual and Excel base scores, scoped deductions and historical listings merged into `main` at `674fbe9` and passed the M3 regression. [PR 5](https://github.com/samio5/comprehensive-evaluation-system/pull/5) |
| Calculation and ranking (M3) | SUM and WEIGHTED summaries, scoped class and major rankings, personal breakdowns and atomic refresh passed 120 H2 tests and disposable MySQL 8 REST and Chrome workflows. Base-score and deduction edits publish on the next calculation. [Test results](TEST_RESULTS.md) |
| GitHub Actions | **Backend Maven Verify** and **Frontend Lint and Build** passed on M2's final PR head `f4ead91`. GitHub reports M3 checks for the current head. [M2 run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51451831023) · [M3 checks](https://github.com/samio5/comprehensive-evaluation-system/pull/6/checks) |
| CR-6A (M4) | M1 uses the configured category maximum per approval. M3 applies the original MVP's per-period category cap and displays effective points. The raw-versus-effective breakdown and change acceptance are pending. |
| CR-6B (M5) | M1 records and displays submission, resubmission and both review tiers. Immutable history acceptance, including deletion and ordering checks, is pending. |
| Reports and charts | Excel export and statistics outstanding |
| QA and defense | Independent regression suites ran. Peer testing, the course test-case table, report, slides and rehearsal remain pending. |

See [test evidence](TEST_RESULTS.md) and [next steps](HANDOFF.md). Replace stale entries as work is verified.
