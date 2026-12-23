# Working in the Comprehensive Evaluation System

Read [the handoff](docs/development/HANDOFF.md) and [project status](docs/development/PROJECT_STATUS.md) first. Check the current branch, working tree and recent history. Use the [master plan](docs/development/MASTER_PLAN.md) to locate the requested milestone. Read the relevant design and source files before editing.

## Project conventions

- Keep Java 21, Spring Boot, MyBatis-Plus, MySQL 8, React JSX, Vite, Tailwind and shadcn/ui. Use the Maven wrapper and npm lockfile.
- Follow Controller → Service → Mapper. Validate DTOs and use the existing Result and exception conventions. Enforce role, ownership and class access on the server for reads, writes, downloads and exports.
- Reuse the existing routes, shared API client, layout, dialogs, tables, badges and notifications. Keep code and comments clear enough for a live defense.
- Follow [recorded decisions](docs/development/DECISIONS.md) and [instructor changes](docs/development/CHANGE_REQUESTS.md). Raise unresolved business rules before relying on them.
- Keep credentials, local configuration and uploaded evidence out of Git. The schema script drops student_eval. Use a disposable database for setup tests.

## Workflow

1. Preserve local changes. Check live remote state before synchronization. Use feature branches and pull requests for approved milestones.
2. Test each coherent change using [the verification guide](docs/development/TEST_RESULTS.md). Inspect staged contents and whitespace before committing.
3. Follow the existing type(scope): summary format. Preserve authorship and history. Never backdate, force-push or add AI attribution trailers. Keep the required academic AI Usage Log accurate.
4. Record actual results and outstanding risks. Update project status and replace stale handoff details at milestone boundaries. Distinguish local, pushed and merged work.

## Knowledge graph

When the user types /graphify, use the installed graphify skill or its instructions before doing anything else.
