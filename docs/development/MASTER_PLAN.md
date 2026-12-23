# Delivery plan

Continue the existing Topic 6 system. The calendar below follows the supplied schedule. The [repository roadmap](../superpowers/plans/2026-12-15-roadmap.md) moved some implementation dates forward. These dates are targets, not evidence of completion.

| Target | Work and dependencies | Acceptance evidence |
| --- | --- | --- |
| Baseline | Verify access and tools, reconcile local and remote main, check approved skills and dependencies | Clean baseline, reproducible setup and recorded test results |
| Dec 18–19 | Verify authentication, organization, rules, periods, student applications and proof files | Four-role browser checks and negative API tests |
| Dec 20 | Add representative and advisor queues, decisions, returns, resubmission and atomic batch review. Add base scores and deductions | Full two-tier cycle, access denials and rollback tests |
| Dec 21 | Calculate scores after final decisions and on demand. Implement breakdowns, class and major ranks | Seed totals, ties and scoped rankings verified. Record the original MVP revision |
| Dec 22 | Assess the verified baseline against [both instructor changes](CHANGE_REQUESTS.md). Deliver each through a separate PR. Add class and individual Excel reports | Before/after evidence and regression tests for each request. Export values match the UI |
| Dec 23 | Add statistics, JUnit and Playwright coverage, test-case table and peer session | Score distribution, category counts and review progress verified. Record genuine peer findings |
| Dec 24 | Fix and retest defects. Verify README and SQL setup. Finish report, slides and rehearsal | Issue closure evidence, reproducible setup, demo accounts, report and slides |
| Dec 25 | Final submission and individual defense | Source, SQL, README, design, tests, report and live demo ready |

## Implementation map

- Review and score entry extend backend services, controllers, DTOs and mappers, plus frontend review and score pages and App.jsx.
- Scoring and reports share score summaries, scoped queries and mapper SQL. Verify MySQL behavior independently of H2.
- Keep the [requirements](../requirements/01-requirements-analysis.md), [design](../superpowers/specs/2026-12-15-student-evaluation-system-design.md), [ER diagram](../design/01-er-diagram.md), [flows](../design/02-flowcharts.md) and [wireframes](../design/03-wireframes.md) aligned with delivered behavior.

## Assessment

Record the actual checkpoint history. The handout specifies design on Day 2, MVP on Day 5, changes issued on Day 6 and delivered by Day 8, peer testing on Day 8 and fixes on Day 9. Collect 3–5 reproducible peer issues with screenshots. Include a 0.5–1 page AI Usage Log covering tools, assisted modules, real defects and verification. Rehearse a 3–5 minute live demo and 2–3 minute walkthrough with questions.
