<p align="center">
  <img src="docs/assets/readme/banner.svg" alt="Comprehensive Evaluation System · Software Project Training, Topic 6" width="100%">
</p>

# Student Comprehensive Evaluation & Conduct Credit Management System

Students submit proof for conduct-credit claims, class representatives and advisors review them, and the system publishes scores, rankings, and Excel reports.

**Software Project Training · Topic 6 (Advanced) · Sam**

[Quick start](#quick-start) · [Screenshots](#screenshots) · [How it works](#how-it-works) · [Verification](#verification) · [Project docs](#project-docs)

**Java 21** · **Spring Boot 3** · **MySQL 8** · **React 19** · **Vite** · **ECharts**

## Screenshots

[![Advisor statistics with score distribution, applications by category, and review progress](docs/assets/readme/statistics.png)](docs/assets/readme/statistics.png)

*Advisor statistics for a selected evaluation period, using seeded demo data.*

| Student score breakdown | Excel ranking export |
| --- | --- |
| [![My Score showing raw and effective bonus points](docs/assets/readme/score-breakdown.png)](docs/assets/readme/score-breakdown.png) | [![Advisor export page with tied ranks and gaps](docs/assets/readme/rankings-export.png)](docs/assets/readme/rankings-export.png) |
| Students see what they earned and what counts after the category cap. | Staff download published rankings, including ties and gaps caused by class visibility. |

<details>
<summary><strong>See the student review history</strong></summary>

The timeline records submissions, returns, resubmissions, and decisions with actor, timestamp, status, and comments.

[![Student application with a timeline of both review tiers](docs/assets/readme/review-history.png)](docs/assets/readme/review-history.png)

</details>

## How it works

```mermaid
flowchart LR
    A["Student submits proof"] --> B["Class representative reviews"]
    B -->|Approves| C["Advisor reviews"]
    C -->|Confirms| D["Score is published"]
    B -->|Returns| E["Student revises"]
    C -->|Returns| E
    E -->|Resubmits| B
```

| Role | What they do |
| --- | --- |
| Student | Submit applications with PDF, JPG, or PNG proof, follow review history, and view personal scores and class rankings. |
| Class representative | Review claims from their own class, with another representative required for their own claims. |
| Advisor | Review assigned classes, confirm claims individually or in a batch, enter or import base scores, record deductions, and view reports and statistics. |
| Administrator | Manage users, classes, advisor assignments, scoring categories and rules, and periods. View results and reporting across classes. |

The backend uses Spring Security and JWT for authentication and enforces class and ownership scope on API requests. MyBatis-Plus and MySQL handle persistence and ranking queries. The frontend uses React, Tailwind CSS 4, and shadcn/ui, with ECharts for statistics and EasyExcel for workbooks.

## Quick start

Install **JDK 21**, **MySQL 8.0.16+**, and **Node.js 22+**. The repository includes the Maven wrapper.

### 1. Set up the database

> [!WARNING]
> `sql/schema.sql` drops and recreates `student_eval`. Run it only on a fresh or disposable database instance. For an existing installation, follow the upgrade instructions below.

Start MySQL and open its client **from the repository root**. These commands work from a VS Code PowerShell terminal or a shell on macOS or Linux.

```text
mysql -u root -p
```

Run the following **at the MySQL prompt** to create the schema and load demo data.

```sql
SOURCE sql/schema.sql
SOURCE sql/seed.sql
EXIT
```

### 2. Start the backend

Open a terminal at the repository root. Set `DB_USERNAME` and `DB_PASSWORD` to your local MySQL credentials. On Windows PowerShell:

```powershell
cd backend
$env:DB_USERNAME = "root"
$mysqlPassword = Read-Host "MySQL password" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $mysqlPassword).Password
.\mvnw.cmd spring-boot:run
```

On macOS or Linux, provide the same environment variables and run `./mvnw spring-boot:run` from `backend/`. Leave the API running on port **8080**.

<details>
<summary><strong>Backend settings and database upgrades</strong></summary>

| Variable | Local default or purpose |
| --- | --- |
| `DB_URL` | MySQL at `localhost:3306/student_eval`. Set a JDBC URL to use another instance. |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | `root`. Override with your local password. |
| `JWT_SECRET` | Development default. Use a separate secret of at least 32 characters outside local development. |
| `UPLOAD_DIR` | `uploads`, relative to the backend working directory. |

Keep credentials and uploaded proof files out of Git.

To upgrade an existing database, stop the API and back up `student_eval`. Apply each outstanding migration once, in order. For M2 data, start with the [M3 snapshot migration](sql/migrations/003_score_result_snapshot.sql). For M3 or M4 data, apply the [M5 audit trail migration](sql/migrations/005_review_audit_trail.sql). The migration account needs permission to alter tables and create triggers.

An `Unknown column 'reviewer_name'` error can indicate an outstanding M5 migration. After upgrading, check **My Applications** for a saved draft before retrying a failed submission. Reattach any proof that was only selected in the browser.

Review events are append-only. MySQL blocks event updates and deletes, as well as deletion of referenced applications or accounts. Keep foreign key checks enabled and separate schema and trigger administration privileges from the runtime account. Direct SQL inserts remain a trusted database operation. Legacy events keep their actor IDs and display the current account name when an event-time name is unavailable.

</details>

### 3. Start the frontend

Open a second terminal at the repository root. On Windows PowerShell:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

On macOS or Linux, use `npm ci` and `npm run dev`. Open **[http://localhost:5173](http://localhost:5173)**. Vite proxies `/api` to the backend on port 8080.

### 4. Try the seeded demo

The seeded demo accounts use the password **`123456`**. Use these only with local demo data.

| Username | Role | Demo scope |
| --- | --- | --- |
| `student` | Student | 2024 Computer Science 1 |
| `rep` | Class representative | 2024 Computer Science 1 |
| `advisor` | Advisor | 2024 Computer Science 1 and 2 |
| `advisor2` | Advisor | 2024 Software Engineering 1 |
| `admin` | Administrator | All classes |

To publish the seeded scores, sign in as `advisor`, open **Rankings**, select the active period and **2024 Computer Science 1**, then click **Recalculate**. On the untouched seed, Zhang Wei should show **85.00** and Huang Li **74.00**. Sign in as `student` and open **My Score** to see Zhang Wei's breakdown. More demo accounts are listed in [the seed script](sql/seed.sql).

## Verification

| Check | Command | Run from |
| --- | --- | --- |
| Backend tests and package verification | `./mvnw verify` or `.\mvnw.cmd verify` | `backend/` |
| Frontend lint and build | `npm run lint`, then `npm run build` | `frontend/` |

The Maven suite uses H2. Separate Chrome and REST acceptance runs use disposable MySQL 8 and cover the four roles, audit and bonus-cap changes, and workbook and chart values. GitHub Actions runs backend verification and frontend lint and build on pull requests to `main`. [Verification record](docs/development/TEST_RESULTS.md) · [GitHub Actions](https://github.com/samio5/comprehensive-evaluation-system/actions/workflows/pr-checks.yml)

## Project docs

| Explore | Reference |
| --- | --- |
| Requirements and design | [Requirements](docs/requirements/01-requirements-analysis.md) · [Technical design](docs/superpowers/specs/2026-12-15-student-evaluation-system-design.md) |
| Data model and screens | [ER diagram](docs/design/01-er-diagram.md) · [Workflow diagrams](docs/design/02-flowcharts.md) · [Wireframes](docs/design/03-wireframes.md) |
| Instructor changes | [CR-6A category caps and CR-6B audit trail](docs/development/CHANGE_REQUESTS.md) |
| Project progress | [Status](docs/development/PROJECT_STATUS.md) · [Delivery plan](docs/development/MASTER_PLAN.md) · [Handoff](docs/development/HANDOFF.md) |
