# M8 score recalculation investigation

P-02 and the dependent P-03 reporting checks passed on a fresh seed at the merged M6 application revision `115e38290c13940858036ffadeabf0e1cff974a0`. The discrepancy from Sam's guided rehearsal did not reproduce. This is a maintainer investigation, and M8 is documentation only. See the [verification record](TEST_RESULTS.md#milestone-8-qa-closure) for the separate peer-session status.

## Original demo on 2026-12-24

Sam reported saving the **Cultural & Sports Activities** max points at 3.10 as administrator and running **Recalculate** as advisor with **2025-2026 Academic Year** and **2024 Computer Science 1** selected. The screenshots showed the saved cap, raw and effective points of 3.25, and a total of 88.25. Rankings and both workbooks showed class rank 1 and total 88.25. Statistics showed one published result, six submitted applications and three closed.

Read-only API checks found one result in Class 1 and none in Class 2. The local MySQL binary log showed the score summary written at 16:04:24 and the category cap changed from 10.00 to 3.10 at 16:12:07. There were no later score-summary writes in the available log at inspection. Class publication after the cap change did not commit in the inspected session. The original recalculation request, response and user feedback were unavailable, so the evidence cannot establish whether the request reached the server or explain why publication did not occur.

## Disposable replay on 2026-12-24

The replay used Java 21, MySQL 8.0.46 and Chrome 159.0.8154.113 in a separate environment with fresh synthetic data. The seed started with 13 accounts, eight applications and zero score summaries. The [verification guide](TEST_RESULTS.md) documents the disposable stack. The workflow starts with a sports application that goes through submission, return, resubmission and both review tiers, ending with an advisor confirmation at 3.25 points. The administrator then saves the lower cap and the advisor recalculates for the period and class listed above.

| Check | Observed result |
| --- | --- |
| Approval and cap change | Confirmation published 3.25 raw and effective sports points and total 88.25. Saving the cap at 3.10 left the published score at 88.25 until recalculation. |
| P-02 request and feedback | The advisor clicked **Recalculate** on Rankings. `POST /api/score-results/recalculate` with `{"periodId":"1","classId":1}` returned HTTP 200 and `{"code":200,"message":"ok","data":null}`. Rankings displayed **Scores recalculated.** and four rows. |
| P-02 snapshots | My Score and the follow-up API read showed raw sports points 3.25, effective points 3.10 and total 88.10. Class 1 had four published results and Class 2 had none. |
| P-03 reporting | Rankings and both XLSX workbooks showed the demo student at class rank 2 and total 88.10. Class Statistics showed four published results, six submitted applications and three closed. |
| Supporting checks | P-01 passed with five attributed timeline events, and P-04 passed both access denials. The Maven wrapper passed 133 tests with zero failures, errors or skips. Frontend lockfile install, lint and build passed. Vite reported its existing main chunk size warning. |

The disposable replay services were stopped after verification. The maintainer's local evidence includes the original rehearsal notes and screenshots, the replay log, browser captures and score snapshots. Those artifacts are stored privately.
