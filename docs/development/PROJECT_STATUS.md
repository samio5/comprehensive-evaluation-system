# Project status

Milestone 4 adds snapshot-backed raw and effective bonus points to the personal breakdown. Verification began from synchronized `main` at `9ba2235` using the verified original MVP scoring behavior. [M4 evidence](TEST_RESULTS.md)

Milestone 3 merged into `main` at [`db92c45`](https://github.com/samio5/comprehensive-evaluation-system/commit/db92c45a4b905374789854a2238b39876637f1b1) from reviewed head `428e61e`. The verified original MVP application and regression revision is [`729e76e8f62ba88df60c98856de69866a21aa3ee`](https://github.com/samio5/comprehensive-evaluation-system/commit/729e76e8f62ba88df60c98856de69866a21aa3ee). [PR 6](https://github.com/samio5/comprehensive-evaluation-system/pull/6)

| Area | Evidence and limitations |
| --- | --- |
| Verified application baseline | [6cbce3a](https://github.com/samio5/comprehensive-evaluation-system/commit/6cbce3a) includes [PR 2](https://github.com/samio5/comprehensive-evaluation-system/pull/2), which merged catalog, admin screens, student applications and attachments |
| Milestone 0 documentation | [PR 3](https://github.com/samio5/comprehensive-evaluation-system/pull/3) merged into `main` at `13f9425` |
| Dec 18–19 | Independently checked on MySQL with four-role browser coverage. M1 fixed and regression-tested the stale status on the open list and detail |
| Design and MVP/Git checkpoints | Student confirmed both completed. Instructor checkpoints and independent software verification are separate |
| Review (M1) | Two-tier queues, protected proof access, decisions, resubmissions, history and atomic batches merged into `main` at `fd45cd3`. Rechecked on M2's disposable MySQL stack. [PR 4](https://github.com/samio5/comprehensive-evaluation-system/pull/4) |
| Score entry (M2) | Manual and Excel base scores, scoped deductions and historical listings merged into `main` at `674fbe9` and passed the M3 regression. [PR 5](https://github.com/samio5/comprehensive-evaluation-system/pull/5) |
| Calculation and ranking (M3) | SUM and WEIGHTED summaries, scoped class and major rankings, personal breakdowns and atomic refresh passed 123 H2 tests and disposable MySQL 8 REST and Chrome workflows. Advisor recalculation writes only authorized classes, and confirmation recalculates the applicants. Major ranks use all comparable published results before filtering. [Test results](TEST_RESULTS.md) |
| GitHub Actions | **Backend Maven Verify** and **Frontend Lint and Build** passed on the final M2 PR head `f4ead91` and final M3 PR head `428e61e`. [M2 run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51451831023) · [M3 run](https://github.com/samio5/comprehensive-evaluation-system/actions/runs/51506753512) |
| CR-6A (M4) | Administrator cap and approved-only calculation reuse the MVP's `max_points` and calculation paths. My Score shows raw and effective bonus points from the same publication. Older snapshots retain their published scores and show raw points as unavailable until recalculation. The instructor example and decimal cap change passed in Chrome and REST. [M4 evidence](TEST_RESULTS.md) |
| CR-6B (M5) | M1 records and displays submission, resubmission and both review tiers. Immutable history acceptance, including deletion and ordering checks, is pending. |
| Reports and charts | Excel export and statistics outstanding |
| QA and defense | Independent regression suites ran. Peer testing, the course test-case table, report, slides and rehearsal remain pending. |

See [test evidence](TEST_RESULTS.md) and [next steps](HANDOFF.md). Replace stale entries as work is verified.
