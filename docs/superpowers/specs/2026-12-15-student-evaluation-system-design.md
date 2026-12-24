---
title: Student Comprehensive Evaluation & Conduct Credit Management System — Design
author: Sam
date: 2026-12-15
status: Approved (2026-12-15)
---

# Student Comprehensive Evaluation & Conduct Credit Management System

## 1. Intent

A web system that replaces the paper/Excel process universities use to evaluate students each year.
Students claim bonus points for activities (volunteering, competitions, sports...), a class
representative and then an advisor review each claim, and the system calculates every student's
total score and ranking automatically.

This is the individual 10-day project for the *Software Project Training* course (Topic 6, Advanced).
It is graded on working features (30%), process and Git history (25%), the Day-6 change request (15%)
and the live defense (30%). Every design choice below favours code that is **easy to explain line by
line** over code that is clever.

## 2. Goals, non-goals, anti-goals

**Goals**
- All seven features in the brief working end to end for all four roles.
- Strict role-based access control and data isolation, enforced on the server.
- A clear, explainable status machine for applications (two-tier review with return-and-resubmit).
- Reproducible setup: README + one SQL script + test accounts for every role.
- Steady multi-day Git history with clear messages.

**Non-goals**
- Mobile app / APK, multi-tenant (several universities), email/SMS notifications, cloud file storage.

**Anti-goals** (these would fail the project even if it "works")
- Code Sam cannot explain. No generated boilerplate that is not walked through.
- Permission checks done only in the frontend.
- One big commit, or commits with backdated timestamps.

## 3. Constraints

- Backend Java, frontend JavaScript (teacher). No SQLite (teacher). MySQL.
- Plain JavaScript (`.jsx`), not TypeScript, to match the teacher's requirement.
- Files uploaded to local disk (brief), Excel export (brief).
- Teacher checkpoints: **Fri 2026-12-18**, **Mon 2026-12-21**, **Fri 2026-12-25** (likely final defense).
- A requirement change will be announced mid-project; the design must absorb it.

## 4. Approaches considered

| Approach | Trade-off | Decision |
|---|---|---|
| Spring Boot + Vue 3 + Element Plus (brief's recommendation) | Matches the brief exactly; looks like every other student's project | Considered, then rejected by Sam |
| **Spring Boot + React + shadcn/ui + Tailwind** | Modern, polished UI that stands out; shadcn components are copied into the repo so every UI line is visible and explainable | **Chosen by Sam** (final, 2026-12-15) |
| React UI packaged as Android APK (Capacitor) | Extra wow factor, but adds build tooling to explain and is out of scope for a web project | Rejected by Sam |

Persistence: **MyBatis-Plus** (Claude's call). Simple CRUD uses its built-in methods; rankings,
statistics and review queries are hand-written SQL in mapper XML so Sam can show and explain real
SQL in the defense (the rubric asks about "database queries"). JPA/Hibernate was rejected because it
hides the SQL.

## 5. Architecture

```
Browser (React SPA, port 5173)
   │  JSON over HTTP, header: Authorization: Bearer <JWT>
   ▼
Spring Boot REST API (port 8080)
   Controller  →  Service (business rules, permission checks)  →  Mapper (MyBatis-Plus / SQL)
   │                                     │
   │                                     └── local disk: ./uploads/ (attachments)
   ▼
MySQL 8 (database: student_eval)
```

**Backend stack:** Java 21, Spring Boot 3, Spring Security + JWT (jjwt), MyBatis-Plus, MySQL 8,
Bean Validation, EasyExcel, springdoc-openapi (Swagger UI), JUnit 5 + Mockito, H2 in MySQL mode for
automated tests only.

**Frontend stack:** React 19, Vite, React Router, Axios, Tailwind CSS 4, shadcn/ui, ECharts.
(React 19 instead of 18: the current shadcn/ui components are written for React 19.)

**Backend package layout** (`com.sam.evaluation`):
`config/` (security, CORS, MyBatis), `security/` (JWT filter, current-user helper),
`controller/`, `service/`, `mapper/`, `entity/`, `dto/` (request/response objects),
`common/` (`Result<T>` response wrapper, `BusinessException`, `GlobalExceptionHandler`, enums).

**Uniform API response:** `{ "code": 200, "message": "ok", "data": ... }`. Errors use the same shape
with codes 400 (validation), 401 (not logged in), 403 (wrong role / other class's data),
404, 409 (illegal status change / duplicate).

## 6. Roles and data isolation

| Role | Can see / do |
|---|---|
| **STUDENT** | Own applications, own scores and breakdown, own class ranking |
| **CLASS_REP** | Everything a student can + first-tier review of applications **from own class only** |
| **ADVISOR** | Second-tier review, base-score and deduction entry, rankings for **assigned classes only** |
| **ADMIN** | Majors, classes, users, role/class assignments, categories and rules, all data, exports |

Isolation rule: every service method that reads or writes student data calls a single helper,
`DataScopeService.checkClassAccess(currentUser, classId)`, which throws 403 when the user has no
right to that class. Frontend hiding of menus is only a convenience; the server is the gate.

## 7. Data model (first version; ER diagram on Day 2)

- `major` (id, name)
- `clazz` (id, name, major_id, grade_year)
- `user` (id, username, password_hash, real_name, role, class_id nullable, status)
- `advisor_class` (advisor_id, class_id) — many-to-many assignment
- `eval_period` (id, name e.g. "2025-2026 Academic Year", start_date, end_date, is_active)
- `eval_category` (id, name, type BONUS|DEDUCTION|BASE, weight, max_points, enabled)
- `score_rule` (id, category_id, name e.g. "Provincial competition 1st prize", default_points)
- `bonus_application` (id, student_id, period_id, category_id, rule_id, title, description,
  claimed_points, final_points, status, version, created_at, updated_at)
- `attachment` (id, application_id, original_name, stored_path, size, content_type)
- `review_record` (id, application_id, reviewer_id, tier 1|2, action, comment, created_at) — full audit trail
- `base_score` (student_id, period_id, academic_score, entered_by) — unique per student+period
- `deduction_record` (id, student_id, period_id, category_id, points, reason, entered_by)
- `score_summary` (student_id, period_id, base, bonus, deduction, total, class_rank, major_rank, calculated_at)

## 8. Application status machine

```
DRAFT ──submit──▶ PENDING_REP ──approve──▶ PENDING_ADVISOR ──confirm──▶ APPROVED
                     │   │                     │   │
                     │   └─reject─▶ REJECTED   │   └─reject─▶ REJECTED
                     └─return─▶ RETURNED ◀─────┴─return
RETURNED ──edit & resubmit──▶ PENDING_REP
```

- Only the owner can edit, and only in DRAFT or RETURNED.
- Every transition is validated in one place (`ApplicationStatus.canTransitionTo`) and writes a
  `review_record`. An illegal transition returns 409.
- Reject and return require a comment. The advisor sets `final_points`, which defaults to claimed
  points up to the current category maximum. Rule defaults suggest claim amounts.
- Duplicate guard: a student cannot have two non-rejected applications for the same rule and title
  in the same period (409).
- Optimistic locking (`version`) stops two reviewers acting on the same application at once.
- Batch review: the advisor selects several PENDING_ADVISOR applications and confirms them in one
  transaction; any failure rolls back the batch and reports which item failed.

## 9. Score calculation

Default formula (configurable by admin):
**Total = Base academic score + capped approved bonus category totals − capped deduction category totals**

Optional weighted mode multiplies the base score and each capped bonus category total by their
configured category weights, then subtracts the capped deduction category totals at full value.
The mode is a setting on the evaluation period. Store and rank the final total at two decimal places.

Calculation runs on demand (button for advisor/admin) and after each final confirmation. On demand,
it refreshes the selected class or the caller's eligible classes in the selected major. Confirmation
refreshes each applicant's score and breakdown in the application's period. Staff can use on-demand
calculation after edits to base scores, deductions or scoring settings. Class and major rankings
use SQL window functions partitioned by period and cohort. Major ranks are available after the
whole cohort has published results in the same score mode. Ties share a rank. Advisor class
filters apply after major ranking.

## 10. Screens

- Login (one page; redirects by role)
- Shared layout: sidebar menu by role, top bar with name, role and logout
- Student: Dashboard (my total, breakdown chart), My Applications (list + status badges),
  New/Edit Application (form + file upload), Application detail (review history timeline)
- Class Rep: Review queue (own class), Review detail (attachments preview, approve/reject/return)
- Advisor: Review queue with batch confirm, Base score entry (form + Excel import), Deductions,
  Rankings by class
- Admin: Majors, Classes, Users (+ role/class assignment), Categories & Rules, Periods,
  Rankings by class/major, Statistics (ECharts), Excel exports

## 11. Error handling and edge cases (demo-ready)

Unauthorized access by URL (403 page), expired token (redirect to login), duplicate submission (409),
invalid input (400 with field messages), oversized/invalid file type (only pdf/jpg/png, max 5 MB),
editing an application that is under review (409), reviewing another class's application (403).

## 12. Testing

- JUnit: status machine, score calculation, data-scope checks, controller security (MockMvc).
- Frontend end-to-end: Playwright scripts for the main flow per role.
- A test-case table (in the report) for role isolation, return-and-resubmit, score accuracy and the
  edge cases above.

## 13. Teaching approach (defense preparation)

- Source files stay clean and professional: a short header or Javadoc on each class and public
  method, plus a brief comment only where the logic is not obvious. No tutorial-style comments.
- Code stays simple and conventional (Controller → Service → Mapper, small methods, clear names)
  so any file can be read and explained without extra notes.
- Sam studies each day's code as it is written, so every file can be explained during the defense.
- Before the defense: a rehearsal of random-file questions and two live micro-edits
  (e.g. change max file size, change ranking sort order).

## 14. Left to the builder

Exact column types and indexes, component-level UI layout, Excel sheet styling, seed data contents.
