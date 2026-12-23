# Instructor change requests

Both requests were assigned for Topic 6. After verifying the original MVP, record its commit, compare existing behavior with these criteria and implement remaining gaps in separate pull requests.

## CR-6A — Category Point Cap

Administrators configure a maximum for each bonus category. For each student and evaluation period, sum approved final points per category. Apply min(raw sum, cap) and show raw and effective points in the personal breakdown.

| Example | Raw | Cap | Effective |
| --- | ---: | ---: | ---: |
| Cultural and sports awards of 6, 4 and 3 | 13 | 10 | 10 |

The instructor names max_score. The [schema](../../sql/schema.sql) already has eval_category.max_points. Proposed approach: verify equivalence and retain a single source of truth. Confirm any literal naming requirement before a migration.

Check category administration, calculation service, aggregation SQL, breakdown DTO and personal score page. Test below, equal and above cap, zero, decimals, separate periods, excluded pending claims and recalculation after a cap change.

## CR-6B — Review Audit Trail

Show the student an immutable timeline of all submissions, resubmissions, returns and decisions at both review tiers. Retain actor, time, action and comments for every round.

The existing review_record table includes reviewer, tier, action, status changes, comment and timestamp. Inspect the parent deletion cascade before claiming immutability. Reuse the existing event history and preserve earlier entries.

Check application and review services, review mapper, detail DTO and student application detail page. Verify chronological ordering, including timestamp ties. Test multiple returns, resubmission, final approval, rejection, unauthorized reads, attempted history changes and failed batch rollback.

## Evidence for each request

Record baseline and final revisions, affected database/API/UI behavior, reasons for any unchanged layers, screenshots, actual test results and PR links. Never remove existing behavior to recreate a change.
