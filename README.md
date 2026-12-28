# Student Comprehensive Evaluation & Conduct Credit Management System

Course: Software Project Training — Topic 6 (Advanced)
Author: Sam

A web system for university comprehensive evaluation: students apply for conduct-credit bonus points
with supporting files, class representatives and advisors review them in two tiers, and the system
calculates each student's total score and class/major ranking, with Excel export.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3, Spring Security + JWT, MyBatis-Plus |
| Database | MySQL 8 |
| Frontend | React 19, Vite, JavaScript, Tailwind CSS 4, shadcn/ui, ECharts |

## Roles

Student · Class Representative · Advisor / Instructor · Administrator

## Project status

Design complete. Working so far: login with JWT for all four roles; admin pages for majors, classes,
users and advisor-class assignments, categories and rules, and evaluation periods; students can
create bonus applications with proof files (PDF, JPG, PNG), save drafts, submit them and follow
their status and review history. See
[design spec](docs/superpowers/specs/2026-12-15-student-evaluation-system-design.md),
[requirements](docs/requirements/01-requirements-analysis.md),
[ER diagram](docs/design/01-er-diagram.md), [flowcharts](docs/design/02-flowcharts.md),
[wireframes](docs/design/03-wireframes.md) and [roadmap](docs/superpowers/plans/2026-12-15-roadmap.md).

## Setup

### Requirements

- JDK 21
- MySQL 8.0.16 or newer
- Node.js 22 or newer (frontend)

Maven does not need to be installed: the backend includes the Maven wrapper (`mvnw`, `mvnw.cmd`).

### 1. Create the database

```bash
mysql -u root -p < sql/schema.sql   # creates database student_eval and all tables
mysql -u root -p < sql/seed.sql     # organization, rules, test accounts and demo records
```

Running `schema.sql` again drops and recreates the database. To upgrade an existing database, stop
the API and back up `student_eval` before applying outstanding migrations in order. Apply
[the M3 migration](sql/migrations/003_score_result_snapshot.sql) once if the database is on M2,
then [the M5 migration](sql/migrations/005_review_audit_trail.sql) once if it is on M3 or M4.
The migration account needs permission to alter tables and create triggers.

If the backend log shows `Unknown column 'reviewer_name' in 'field list'`, check whether the
M5 migration is outstanding. After the upgrade, check **My Applications** for an existing draft
before retrying a failed new application. Open that draft and reattach any proof that was only
selected in the browser.

Review events are append-only. MySQL rejects event updates and deletes, as well as deletion of an
application or account referenced by an event. Keep foreign key checks enabled and use a runtime
account without schema or trigger administration permissions. Direct SQL inserts remain a trusted
database operation. Older events keep their actor IDs and display the current account name when no
event-time name was recorded.

### 2. Start the backend

```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

The API runs on <http://localhost:8080>. Database settings default to
`jdbc:mysql://localhost:3306/student_eval`, user `root`, password `root`. Change them with
environment variables:

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/student_eval?...` |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | `root` |
| `JWT_SECRET` | development value; at least 32 characters |
| `UPLOAD_DIR` | `uploads` (folder for proof files, created on first upload) |

Windows PowerShell example: `$env:DB_PASSWORD="your-password"; .\mvnw.cmd spring-boot:run`

### 3. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173> and log in with one of the test accounts below. The Vite dev server
forwards every `/api` request to the backend on port 8080, so start the backend first.

### 4. Run the tests

```bash
cd backend
./mvnw test        # uses an in-memory H2 database, MySQL is not needed
```

### Quick check

```bash
curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"username":"student","password":"123456"}'
```

To publish the demo scores, sign in as `advisor` or `admin`, open **Rankings**, select the active
period and **2024 Computer Science 1**, and click **Recalculate**. The initial totals for Zhang Wei
and Huang Li are 85.00 and 74.00. Sign in as `student` to see Zhang Wei's breakdown under **My Score**.

## Test accounts

All passwords are `123456`.

| Username | Role | Scope |
|---|---|---|
| `admin` | Administrator | all data |
| `advisor` | Advisor | classes 2024 Computer Science 1 and 2 |
| `advisor2` | Advisor | class 2024 Software Engineering 1 |
| `rep` | Class Representative | 2024 Computer Science 1 |
| `student` | Student | 2024 Computer Science 1 |

More demo accounts (`rep2`, `rep3`, `stu1003`, `stu1004`, `stu2002`, `stu2003`, `stu3002`, `stu3003`)
are listed in `sql/seed.sql`.
