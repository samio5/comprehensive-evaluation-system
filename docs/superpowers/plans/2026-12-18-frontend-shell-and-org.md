---
title: Frontend Shell and Organization Management Plan
author: Sam
date: 2026-12-18
---

# Frontend Shell and Organization Management Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan
> task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Admins can manage majors, classes, users, roles and advisor-class assignments through the
API, and every role can log in to a React app that shows the menu for that role.

**Architecture:** Three admin controllers under `/api/admin/**`, protected by
`@PreAuthorize("hasRole('ADMIN')")`, each calling one service. The frontend is a Vite SPA in
`frontend/` with React Router; an `AuthProvider` keeps the token in `localStorage`, an Axios instance
adds the `Authorization` header and sends the user back to login on 401.

**Tech Stack:** Backend as in the foundation plan. Frontend: React 19, Vite, React Router 7, Axios,
Tailwind CSS 4, shadcn/ui (Radix base), lucide-react icons, plain JavaScript (`.jsx`).

**Spec:** `docs/superpowers/specs/2026-12-15-student-evaluation-system-design.md` (sections 6 and 10)
**Wireframes:** `docs/design/03-wireframes.md` (sections 0, 1, 10)

## Global Constraints

- All admin endpoints return 403 for every other role (checked on the server).
- STUDENT and CLASS_REP accounts must have a class; ADVISOR and ADMIN accounts must not.
- Only ADVISOR accounts can have assigned classes. Changing an advisor to another role removes the
  assignments.
- Passwords are at least 6 characters and stored as BCrypt hashes; no response contains a hash.
- An admin cannot disable their own account or remove their own ADMIN role (409).
- A major or class that is still used cannot be deleted (409).
- React 19 instead of the React 18 named in the spec: the current shadcn/ui components are written
  for React 19 (they pass `ref` as a normal prop).

## Review Focus

1. **Deleting a class that still has students** → 409 with a clear message, nothing deleted.
   Test `deleteClassWithStudentsReturns409`.
2. **Creating a student without a class or an advisor with a class** → 400.
   Tests `createStudentWithoutClassReturns400`, `createAdvisorWithClassReturns400`.
3. **Admin disables their own account** → 409, account stays enabled. Test `adminCannotDisableSelf`.
4. **Duplicate username or major name** → 409, even if two requests race (unique index +
   `DuplicateKeyException` handler). Tests `duplicateUsernameReturns409`, `duplicateMajorReturns409`.
5. **Expired token in the browser** → the app clears the token and opens the login page instead of
   showing empty pages. Covered by the Axios 401 interceptor; checked by hand in the browser.

---

### Task 1: Majors and classes API

**Files:** `dto/MajorRequest`, `dto/ClassRequest`, `dto/ClassView`, `service/MajorService`,
`service/ClazzService`, `controller/MajorController`, `controller/ClazzController`; test
`controller/OrgControllerTest`, shared helper `support/ApiTestSupport`.

**Interfaces — Produces:**
- `GET/POST /api/admin/majors`, `PUT/DELETE /api/admin/majors/{id}`
- `GET/POST /api/admin/classes`, `PUT/DELETE /api/admin/classes/{id}`; list items are
  `ClassView(id, name, majorId, majorName, gradeYear, studentCount)`.
- `GlobalExceptionHandler` also maps `DuplicateKeyException` → 409 "Record already exists".

- [ ] Tests: `adminListsMajors`, `createMajor`, `duplicateMajorReturns409`,
  `deleteMajorInUseReturns409`, `studentCannotUseAdminApi` (403), `listClassesShowsMajorAndCount`,
  `createClassWithUnknownMajorReturns400`, `deleteClassWithStudentsReturns409`, `deleteEmptyClass`.
- [ ] Implement, run `./mvnw test` → all green. Commit `feat(org): add major and class management API`.

### Task 2: Users, roles and advisor classes

**Files:** `dto/UserCreateRequest`, `dto/UserUpdateRequest`, `dto/PasswordResetRequest`,
`dto/AdvisorClassesRequest`, `dto/UserView`, `service/UserService`, `controller/UserController`;
test `controller/UserControllerTest`.

**Interfaces — Produces:**
- `GET /api/admin/users?role=&classId=&keyword=` → `List<UserView>`
  (`id, username, realName, role, classId, className, status, advisorClassIds`)
- `POST /api/admin/users`, `PUT /api/admin/users/{id}`, `PUT /api/admin/users/{id}/password`,
  `PUT /api/admin/users/{id}/classes` (advisor assignment, replaces the list)

- [ ] Tests: `listFiltersByRole`, `createdStudentCanLogIn`, `createStudentWithoutClassReturns400`,
  `createAdvisorWithClassReturns400`, `duplicateUsernameReturns409`, `resetPasswordAllowsNewLogin`,
  `disabledUserCannotLogIn`, `adminCannotDisableSelf`, `assignClassesReplacesList`,
  `assignClassesToStudentReturns409`, `changingAdvisorRoleClearsClasses`, `advisorCannotUseAdminApi`.
- [ ] Implement, run → green. Commit `feat(org): add user, role and advisor class management API`.

### Task 3: Frontend scaffold

- [ ] `frontend/` from the Vite React (JavaScript) template, Tailwind 4 via `@tailwindcss/vite`,
  `@` alias to `src`, `npx shadcn@latest init` (Radix base, `tsx: false`), add button, card, input,
  label, field, alert, badge, separator, dropdown-menu, avatar, sheet, sonner, skeleton.
- [ ] Vite dev server proxies `/api` to `http://localhost:8080`.
- [ ] `npm run build` and `npm run lint` pass. Commit `chore(frontend): scaffold React app with Tailwind and shadcn/ui`.

### Task 4: Login, auth and role layout

**Files:** `src/lib/api.js` (Axios, token header, 401 → logout), `src/auth/AuthContext.jsx`
(`AuthProvider`, `useAuth`: `user`, `login(username, password)`, `logout()`),
`src/auth/RequireAuth.jsx` (redirect to `/login`; optional `roles` → 403 page),
`src/config/menu.js` (menu per role, from wireframe section 0), `src/layouts/AppLayout.jsx`
(sidebar, top bar with period, name, role, logout; Sheet menu on small screens),
`src/pages/LoginPage.jsx`, `src/pages/HomePage.jsx`, `src/pages/PlaceholderPage.jsx`,
`src/pages/ForbiddenPage.jsx`, `src/pages/NotFoundPage.jsx`, `src/App.jsx` (routes).

- [ ] Wrong password shows the server message inline; correct login opens `/` with the role menu.
- [ ] Page refresh keeps the user logged in (`GET /api/auth/me`).
- [ ] Student opening `/admin/users` sees the 403 page.
- [ ] Check in Chromium with Playwright for admin, advisor, rep and student; build and lint pass.
- [ ] Commit `feat(frontend): add login page, auth context and role-based layout`.

### Task 5: Docs

- [ ] README (frontend setup), roadmap (Day 4 done). Commit `docs: ...`.
