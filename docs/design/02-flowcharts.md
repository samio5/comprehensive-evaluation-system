---
title: Business Flowcharts
author: Sam
date: 2026-12-15
---

# Business Flowcharts

## 1. Login and data scope

Every request after login carries a JWT. The server decides what the user may see from the role and
class stored in the database, never from what the browser sends.

```mermaid
flowchart TD
  A[User enters username and password] --> B[POST /api/auth/login]
  B --> C{User exists and enabled?}
  C -- no --> E[401 Wrong username or password]
  C -- yes --> D{BCrypt password matches?}
  D -- no --> E
  D -- yes --> F[Create JWT with user id and role, valid 8 hours]
  F --> G[Browser stores token, opens home page for the role]
  G --> H[Later request with Authorization: Bearer token]
  H --> I{Token valid and not expired?}
  I -- no --> J[401, browser returns to login]
  I -- yes --> K{Role allowed for this endpoint?}
  K -- no --> L[403 Forbidden]
  K -- yes --> M{Data in the user's scope?}
  M -- no --> L
  M -- yes --> N[Run the request and return Result]
```

Data scope by role:

| Role | Scope |
|---|---|
| STUDENT | own records only |
| CLASS_REP | own records, plus applications of own class for first-tier review |
| ADVISOR | classes listed in `advisor_class` for that advisor |
| ADMIN | everything |

## 2. Bonus application with two-tier review

```mermaid
flowchart TD
  S1[Student fills in category, rule, title, points] --> S2[Upload proof: pdf, jpg or png, max 5 MB]
  S2 --> S3{Save or submit?}
  S3 -- save --> D([DRAFT])
  D --> S3
  S3 -- submit --> V{Valid? period active, rule enabled, no duplicate}
  V -- no --> VX[400 or 409 with the reason]
  V -- yes --> P1([PENDING_REP])

  P1 --> R1{Class rep of the same class reviews}
  R1 -- approve --> P2([PENDING_ADVISOR])
  R1 -- reject with comment --> RJ([REJECTED])
  R1 -- return with comment --> RT([RETURNED])

  P2 --> R2{Advisor of the class reviews, single or batch}
  R2 -- confirm final points --> AP([APPROVED])
  R2 -- reject with comment --> RJ
  R2 -- return with comment --> RT

  RT --> ED[Student edits the application and files]
  ED --> V

  AP --> SC[Score recalculated for the student's period]
```

Rules checked on every step:

- Only the owner edits, and only in `DRAFT` or `RETURNED`.
- A class rep can review only applications from their own class, and never their own application.
- An advisor can review only classes assigned to them.
- Reject and return need a comment. Each action writes a `review_record`.
- The advisor's final points default to the claimed points up to the current category maximum.
  Rule defaults suggest claim amounts.
- An illegal status change (e.g. confirming a `DRAFT`) returns 409.
- Batch confirmation runs in one transaction: if one item fails, none are saved and the failing
  item is reported.

## 3. Score calculation and ranking

```mermaid
flowchart TD
  T[Advisor or admin clicks Recalculate, or an application is confirmed] --> P[Load the selected or application's period and its score mode]
  P --> L[For each student in the requested class scope or confirmed review]
  L --> B[Base = academic_score from base_score, or 0 if missing]
  B --> C[For each BONUS category: sum final_points of APPROVED applications]
  C --> CAP[Cap each category sum at its max_points]
  CAP --> D[Sum deduction records per category and cap each category sum]
  D --> M{Score mode}
  M -- SUM --> S1[Total = Base + capped bonuses - deductions]
  M -- WEIGHTED --> S2[Total = weighted academic score and capped bonuses minus unweighted deductions]
  S1 --> W[Save row in score_summary]
  S2 --> W
  W --> R[RANK by class and by major with SQL window functions]
  R --> O[Rankings, personal breakdown and Excel export read score_summary]
```

Worked example (SUM mode, seed data): student `student` (Zhang Wei) has base 82.00 and one approved
volunteer application worth 3.00, no deductions, so the total is **85.00**. Student `stu1004`
(Huang Li) has base 79.00, no approved bonus and a 5.00 deduction, so the total is **74.00**.

Ranking SQL used for the class rank:

```sql
RANK() OVER (PARTITION BY class_id ORDER BY total_score DESC) AS class_rank
```

Students with the same total share a rank, and the next rank is skipped (1, 2, 2, 4).
Rank comparisons use the published two-decimal totals. Major ranks require a complete cohort using the same score mode. Advisor results are filtered to assigned classes after major ranks are assigned.
