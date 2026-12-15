---
title: Requirements Analysis
author: Sam
date: 2026-12-15
---

# Requirements Analysis

## 1. Background

At the end of each academic year, universities rank students by a *comprehensive evaluation*
score, which is used for scholarships, honours and party/league recommendations. Today this is
often done with paper forms and Excel sheets passed between students, class representatives and
advisors. That process is slow, hard to audit and error-prone (lost proof, wrong totals, students
seeing other classes' data). This system moves the whole workflow online.

## 2. Feasibility

| Aspect | Assessment |
|---|---|
| Technical | Spring Boot, MySQL and React are mature and well documented. Two-tier review is a status machine; score calculation is SQL aggregation. Feasible in 10 days for one developer. |
| Economic | Free open-source tools only. Runs on one laptop (Java 21, Node 22, MySQL 8). |
| Operational | Users already know the paper process; the screens mirror it (apply → class review → advisor review → ranking). |
| Schedule | 10 working days with checkpoints on 12-18, 12-21 and 12-25; one buffer slot for the change request. |

## 3. Users and roles

| Role | Description |
|---|---|
| Student | Submits bonus applications with proof, tracks status, views own score and rank |
| Class Representative | A student of the class who does the first-tier review for that class |
| Advisor / Instructor | Responsible for one or more classes; second-tier review, enters base scores and deductions |
| Administrator | Maintains majors, classes, users, role assignments, categories, rules and periods |

## 4. Functional requirements

| ID | Requirement | Role |
|---|---|---|
| FR-01 | Log in with username and password; redirect to the role's home page | All |
| FR-02 | Each role sees only its own data scope (own record / own class / assigned classes / all) | All |
| FR-03 | Manage majors and classes (create, edit, delete if unused) | Admin |
| FR-04 | Manage user accounts, reset passwords, enable/disable | Admin |
| FR-05 | Assign class representatives to their class and advisors to classes | Admin |
| FR-06 | Manage evaluation periods; one period is active at a time | Admin |
| FR-07 | Configure evaluation categories (type, weight, maximum points) and scoring rules (default points) | Admin |
| FR-08 | Submit a bonus application with category, rule, description and attachments (pdf/jpg/png, ≤ 5 MB each) | Student |
| FR-09 | Save as draft; view status in real time; edit and resubmit returned applications | Student |
| FR-10 | Enter or import (Excel) base academic scores | Advisor, Admin |
| FR-11 | Enter disciplinary deduction records | Advisor, Admin |
| FR-12 | First-tier review of own class's applications: approve, reject or return with comment | Class Rep |
| FR-13 | Second-tier review of assigned classes: confirm final points, reject or return; batch confirm | Advisor |
| FR-14 | Calculate total scores by the configured rule (sum or weighted) | System |
| FR-15 | Rankings by class and by major; personal itemized breakdown | All (scoped) |
| FR-16 | Export class ranking sheet and individual student report to Excel | Advisor, Admin |
| FR-17 | Statistics charts (score distribution, applications by category, review progress) | Advisor, Admin |

## 5. Non-functional requirements

| ID | Requirement |
|---|---|
| NFR-01 | Passwords stored as BCrypt hashes; JWT expires after 8 hours |
| NFR-02 | All permission checks on the server; forbidden access returns HTTP 403 |
| NFR-03 | Invalid input returns HTTP 400 with a clear message per field |
| NFR-04 | Every review action is recorded (who, when, what, comment) |
| NFR-05 | Setup reproducible from README + one SQL script with test accounts for every role |
| NFR-06 | Pages usable on a laptop and a phone-sized browser window |

## 6. Use cases

```mermaid
flowchart LR
  S([Student]) --- UC1[Submit / edit application]
  S --- UC2[Track status]
  S --- UC3[View score & rank]
  R([Class Rep]) --- UC4[First-tier review]
  R -. is a .-> S
  A([Advisor]) --- UC5[Second-tier review / batch]
  A --- UC6[Enter base scores & deductions]
  A --- UC7[Rankings & export]
  M([Admin]) --- UC8[Manage org & users]
  M --- UC9[Configure categories & rules]
  M --- UC7
```

## 7. Main business flow

```mermaid
flowchart TD
  A[Student creates application] --> B{Submit}
  B --> C[Pending class rep]
  C -->|approve| D[Pending advisor]
  C -->|reject| X[Rejected]
  C -->|return| E[Returned]
  D -->|confirm final points| F[Approved]
  D -->|reject| X
  D -->|return| E
  E -->|edit & resubmit| C
  F --> G[Score recalculated]
  G --> H[Rankings and Excel export]
```
