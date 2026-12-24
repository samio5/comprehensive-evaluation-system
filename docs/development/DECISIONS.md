# Project decisions

## Product and access

- Preserve the [approved architecture](../superpowers/specs/2026-12-15-student-evaluation-system-design.md) and existing business rules.
- A representative's own application requires another representative in the same class. If none is eligible, keep it pending until an administrator assigns one. No self-review or tier bypass.
- For M1, Sam confirmed that the application's category maximum limits the advisor's final points. A rule's default suggests a claim amount. For example, a claim of 3 under a volunteer rule that defaults to 1 per ten hours can be approved for 3. When no adjustment is supplied, the advisor confirms the claim up to the current category maximum.
- M2 staff score entry uses the selected existing period and defaults to the active one. Advisors enter scores for assigned classes and administrators can enter scores for every class. The roster uses current class membership and includes class representatives and students with disabled login accounts.
- Base-score edits update the existing student and period key. Missing scores stay blank, and zero is a saved value. Excel imports require the selected class and period template and match the exact student number stored as the username. Blank scores are skipped. A failed row prevents the entire import from saving. Replacing a different saved score requires explicit selection. Identical scores retain the existing value and actor on retry.
- Deduction entry adds a new record with an enabled deduction category and the authenticated staff member as actor. Listing includes records from categories that were later disabled. Corrections to recorded deductions require a future business rule.
- Compute major ranks across the entire major before filtering rows to the advisor's assigned classes. For example, visible ranks may be 1, 3 and 4. Use the window query for current ranks because stored ranks are refreshed within the authorized write scope. Apply the same data boundaries to exports and statistics. Administrators can see all classes.
- Sam confirmed the ranking flowchart's detailed deduction rule for M3. Cap the sum of recorded points for each deduction category and subtract the result at full value in SUM and WEIGHTED modes. WEIGHTED multiplies the academic score by its configured BASE weight and each capped bonus by its category weight. Round the final total to two decimal places before ranking. A WEIGHTED period needs one enabled BASE category because there is one academic score per student.
- A final confirmation refreshes the applicant's score in the application's period. On-demand recalculation uses the selected class or the classes the caller may access in the selected major. Saved base scores, imports, deductions and configuration edits take effect when those scores are next calculated. Major ranking uses the full published cohort and requires every student in the major to have a result in the same score mode. An administrator can publish the entire major from Rankings.
- Preserve the original MVP and capture a verified baseline before addressing both [change requests](CHANGE_REQUESTS.md). Retain existing capabilities and document overlap honestly.

## Engineering workflow

- Use synchronized main as the base for feature branches. Push verified increments, open PRs and merge after verification. Keep CR-6A and CR-6B separate.
- For implementation, verify the historical author email and configure Sam locally for this repository only. Preserve global settings and all earlier commits.
- Once implementation is approved, install verified compatible requested skills and dependencies. Check superpowers, frontend-design, webapp-testing, JaimeJunr/claude-code-frontend-skills and shadcn. Verify EasyExcel, ECharts and Playwright compatibility. Ask before substitutions or incompatible installs.
- Maintain genuine commit timing, test evidence and academic disclosures. The student confirmed both instructor checkpoints. Peer testing is still required.
