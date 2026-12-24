---
title: ER Diagram and Data Dictionary
author: Sam
date: 2026-12-15
---

# ER Diagram and Data Dictionary

Database: `student_eval` (MySQL 8, InnoDB, `utf8mb4`). The script is in `sql/schema.sql`.

## 1. ER diagram

```mermaid
erDiagram
  major ||--o{ clazz : "has"
  clazz ||--o{ sys_user : "students and reps belong to"
  sys_user ||--o{ advisor_class : "advisor is assigned"
  clazz ||--o{ advisor_class : "is advised by"
  eval_category ||--o{ score_rule : "defines"
  eval_period ||--o{ bonus_application : "contains"
  sys_user ||--o{ bonus_application : "student submits"
  eval_category ||--o{ bonus_application : "classifies"
  score_rule ||--o{ bonus_application : "is claimed by"
  bonus_application ||--o{ attachment : "has proof"
  bonus_application ||--o{ review_record : "audit trail"
  sys_user ||--o{ review_record : "reviewer writes"
  sys_user ||--o{ base_score : "student has"
  eval_period ||--o{ base_score : "per period"
  sys_user ||--o{ deduction_record : "student receives"
  eval_category ||--o{ deduction_record : "classifies"
  eval_period ||--o{ deduction_record : "per period"
  sys_user ||--o{ score_summary : "student result"
  eval_period ||--o{ score_summary : "per period"

  major {
    bigint id PK
    varchar name UK
  }
  clazz {
    bigint id PK
    varchar name UK
    bigint major_id FK
    smallint grade_year
  }
  sys_user {
    bigint id PK
    varchar username UK
    varchar password_hash
    varchar real_name
    varchar role
    bigint class_id FK "null for advisor and admin"
    tinyint status
  }
  advisor_class {
    bigint advisor_id PK, FK
    bigint class_id PK, FK
  }
  eval_period {
    bigint id PK
    varchar name UK
    date start_date
    date end_date
    tinyint is_active
    varchar score_mode "SUM or WEIGHTED"
  }
  eval_category {
    bigint id PK
    varchar name UK
    varchar type "BASE, BONUS or DEDUCTION"
    decimal weight
    decimal max_points
    tinyint enabled
  }
  score_rule {
    bigint id PK
    bigint category_id FK
    varchar name
    decimal default_points
    tinyint enabled
  }
  bonus_application {
    bigint id PK
    bigint student_id FK
    bigint period_id FK
    bigint category_id FK
    bigint rule_id FK
    varchar title
    decimal claimed_points
    decimal final_points
    varchar status
    int version
  }
  attachment {
    bigint id PK
    bigint application_id FK
    varchar original_name
    varchar stored_path
    bigint file_size
  }
  review_record {
    bigint id PK
    bigint application_id FK
    bigint reviewer_id FK
    varchar reviewer_name
    tinyint tier
    varchar action
    varchar from_status
    varchar to_status
    varchar comment
    datetime created_at
  }
  base_score {
    bigint id PK
    bigint student_id FK
    bigint period_id FK
    decimal academic_score
  }
  deduction_record {
    bigint id PK
    bigint student_id FK
    bigint period_id FK
    bigint category_id FK
    decimal points
  }
  score_summary {
    bigint id PK
    bigint student_id FK
    bigint period_id FK
    decimal total_score
    int class_rank
    int major_rank
    varchar score_mode
    text breakdown_json
  }
```

## 2. Design decisions

| Decision | Reason |
|---|---|
| Table `sys_user` instead of `user` | `user` clashes with the MySQL system schema name and needs quoting in many tools. |
| Table `clazz` instead of `class` | `class` is a Java keyword, so the entity would be awkward to name. |
| One `role` column per user | Each person has exactly one role. A class representative is still a student of the class, so the rep only needs `role = CLASS_REP` and a `class_id`. |
| `advisor_class` join table | An advisor can look after several classes and a class can have more than one advisor. |
| Points as `DECIMAL(6,2)` | Scores like 2.5 points must add up exactly. `FLOAT` would give rounding errors in totals. |
| `version` column on `bonus_application` | Optimistic locking: if two reviewers act on the same application at once, the second update fails instead of overwriting the first. |
| `review_record` keeps every action | Gives a full audit trail (who, when, what, comment) for NFR-04 and the student's history timeline. |
| `score_summary` stores results | Save the calculated totals, ranks and itemized breakdown together for each student and period. |
| `score_mode` on `eval_period` | Switching between "sum" and "weighted" totals is a setting, not a code change. |
| Status and role stored as `VARCHAR` with `CHECK` | Readable in the database and easy to map to Java enums; MySQL 8.0.16+ enforces `CHECK`. |

## 3. Data dictionary

### major
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK, auto increment |
| name | VARCHAR(64) | no | unique, e.g. "Computer Science and Technology" |
| created_at | DATETIME | no | default now |

### clazz
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| name | VARCHAR(64) | no | unique, e.g. "2024 Computer Science 1" |
| major_id | BIGINT | no | FK → major.id |
| grade_year | SMALLINT | no | enrolment year, e.g. 2024 |
| created_at | DATETIME | no | |

### sys_user
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| username | VARCHAR(32) | no | unique login name (student number for students) |
| password_hash | VARCHAR(100) | no | BCrypt hash, never the plain password |
| real_name | VARCHAR(32) | no | |
| role | VARCHAR(16) | no | `STUDENT`, `CLASS_REP`, `ADVISOR`, `ADMIN` |
| class_id | BIGINT | yes | FK → clazz.id; required for STUDENT and CLASS_REP |
| status | TINYINT | no | 1 = enabled, 0 = disabled |
| created_at, updated_at | DATETIME | no | |

### advisor_class
| Column | Type | Null | Notes |
|---|---|---|---|
| advisor_id | BIGINT | no | PK part, FK → sys_user.id |
| class_id | BIGINT | no | PK part, FK → clazz.id |

### eval_period
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| name | VARCHAR(64) | no | unique, e.g. "2025-2026 Academic Year" |
| start_date, end_date | DATE | no | `end_date >= start_date` |
| is_active | TINYINT | no | only one active period (enforced in the service) |
| score_mode | VARCHAR(16) | no | `SUM` (default) or `WEIGHTED` |
| created_at | DATETIME | no | |

### eval_category
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| name | VARCHAR(64) | no | unique |
| type | VARCHAR(16) | no | `BASE`, `BONUS`, `DEDUCTION` |
| weight | DECIMAL(4,2) | no | used in WEIGHTED mode, 0–1 |
| max_points | DECIMAL(6,2) | no | cap per student per period |
| sort_order | INT | no | display order |
| enabled | TINYINT | no | |

### score_rule
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| category_id | BIGINT | no | FK → eval_category.id |
| name | VARCHAR(128) | no | e.g. "Provincial competition, first prize"; unique per category |
| default_points | DECIMAL(6,2) | no | suggested points for this item |
| enabled | TINYINT | no | |

### bonus_application
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| student_id | BIGINT | no | FK → sys_user.id |
| period_id | BIGINT | no | FK → eval_period.id |
| category_id | BIGINT | no | FK → eval_category.id (BONUS type) |
| rule_id | BIGINT | no | FK → score_rule.id |
| title | VARCHAR(128) | no | |
| description | VARCHAR(1000) | yes | |
| claimed_points | DECIMAL(6,2) | no | `> 0` |
| final_points | DECIMAL(6,2) | yes | set by the advisor on confirmation |
| status | VARCHAR(20) | no | `DRAFT`, `PENDING_REP`, `PENDING_ADVISOR`, `APPROVED`, `REJECTED`, `RETURNED` |
| version | INT | no | optimistic lock |
| created_at, updated_at | DATETIME | no | |

Indexes: `(student_id, period_id)`, `(status)`.

### attachment
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| application_id | BIGINT | no | FK → bonus_application.id, cascade delete |
| original_name | VARCHAR(255) | no | file name shown to users |
| stored_path | VARCHAR(255) | no | relative path under `./uploads/` |
| file_size | BIGINT | no | bytes, ≤ 5 MB |
| content_type | VARCHAR(100) | no | pdf, jpeg or png |
| created_at | DATETIME | no | |

### review_record
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| application_id | BIGINT | no | FK → bonus_application.id, restricts deletion |
| reviewer_id | BIGINT | no | FK → sys_user.id (the student for SUBMIT) |
| reviewer_name | VARCHAR(32) | yes | Display name saved at the event. Legacy rows have the actor ID only |
| tier | TINYINT | no | 0 = student action, 1 = class rep, 2 = advisor |
| action | VARCHAR(16) | no | `SUBMIT`, `APPROVE`, `REJECT`, `RETURN`, `CONFIRM` |
| from_status, to_status | VARCHAR(20) | no | |
| comment | VARCHAR(500) | yes | required for REJECT and RETURN |
| created_at | DATETIME | no | History sorts by this time, then by event ID |

MySQL rejects changes to existing review rows. Each application decision appends its event in the
same transaction. A `SUBMIT` from `RETURNED` appears as a resubmission.

### base_score
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| student_id, period_id | BIGINT | no | unique together |
| academic_score | DECIMAL(6,2) | no | 0–100 |
| entered_by | BIGINT | no | FK → sys_user.id |
| created_at, updated_at | DATETIME | no | |

### deduction_record
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| student_id, period_id, category_id | BIGINT | no | category must be DEDUCTION type |
| points | DECIMAL(6,2) | no | positive number that is subtracted |
| reason | VARCHAR(255) | no | |
| entered_by | BIGINT | no | |
| created_at | DATETIME | no | |

### score_summary
| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT | no | PK |
| student_id, period_id | BIGINT | no | unique together |
| class_id, major_id | BIGINT | no | copied for fast ranking queries |
| base_score, bonus_score, deduction_score, total_score | DECIMAL(7,2) | no | |
| class_rank, major_rank | INT | no | `RANK()`, ties share a rank |
| calculated_at | DATETIME | no | |
| score_mode | VARCHAR(16) | yes | Mode at calculation time |
| breakdown_json | TEXT | yes | Applied category points and contributions at calculation time |
