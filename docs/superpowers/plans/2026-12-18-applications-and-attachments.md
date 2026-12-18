---
title: Applications and Attachments Plan
author: Sam
date: 2026-12-18
---

# Applications and Attachments Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan
> task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Admins can manage the organization, categories, rules and periods in the browser, and a
student can create a bonus application with proof files, save it as a draft, edit it, submit it
and follow it on the My Applications page.

**Architecture:** New admin controllers for periods, categories and rules under `/api/admin/**`; a
read-only `/api/catalog` endpoint for the application form; `ApplicationService` for the student
side of the status machine; `AttachmentService` storing files under a configurable folder
(`app.upload-dir`, default `./uploads`). Every read of another user's application goes through
`DataScopeService`. The frontend adds the admin pages and the student pages from the wireframes.

**Tech Stack:** As in the earlier plans. New shadcn/ui components: table, dialog, alert-dialog,
select, textarea, checkbox.

**Spec:** `docs/superpowers/specs/2026-12-15-student-evaluation-system-design.md` (sections 6, 8, 10, 11)
**Wireframes:** `docs/design/03-wireframes.md` (sections 3, 4, 5, 10, 11)

## Global Constraints

- Only the owner edits an application, and only in DRAFT or RETURNED; other states return 409.
- Every status change is checked by `ApplicationStatus.canTransitionTo` and writes a `review_record`.
- `0 < claimed points <= category max_points`; the rule must belong to the category; both must be
  enabled and the category must be of type BONUS (400 otherwise).
- New applications go into the single active period; with no active period, creation returns 409.
- Duplicate guard: same student, period, rule and title (ignoring case and spaces) with a status other
  than REJECTED returns 409.
- Files: pdf, jpg or png only (extension and file signature both checked), at most 5 MB each and 5
  per application. Submitting needs at least one file.
- A student sees only their own applications; a class rep also sees their class; an advisor sees
  assigned classes; an admin sees all (403 otherwise).

## Review Focus

1. **Editing an application that is already under review** → 409, nothing changes.
   Test `editPendingApplicationReturns409`.
2. **A renamed `.exe` uploaded as `.pdf`** → 400 because the file signature is wrong.
   Test `fakePdfIsRejected`.
3. **A student opening another student's application or file by id** → 403.
   Tests `studentCannotSeeOthersApplication`, `studentCannotDownloadOthersFile`.
4. **Two tabs saving the same draft** → the second save gets 409 from the optimistic lock instead of
   silently overwriting. Test `staleVersionReturns409`.
5. **Deleting a category or period that is already used** → 409 with a hint to disable it instead.
   Tests `deleteUsedCategoryReturns409`, `deleteUsedPeriodReturns409`.

---

### Task 1: Periods, categories and rules API

**Files:** `dto/PeriodRequest`, `dto/CategoryRequest`, `dto/RuleRequest`, `dto/CatalogCategory`,
`service/PeriodService`, `service/CategoryService`, `controller/PeriodController`,
`controller/CategoryController`, `controller/CatalogController`; test `controller/CatalogControllerTest`.

**Interfaces — Produces:**
- `GET/POST /api/admin/periods`, `PUT/DELETE /api/admin/periods/{id}`,
  `PUT /api/admin/periods/{id}/activate` (exactly one active period afterwards)
- `GET/POST /api/admin/categories`, `PUT/DELETE /api/admin/categories/{id}`
- `GET /api/admin/rules?categoryId=`, `POST /api/admin/rules`, `PUT/DELETE /api/admin/rules/{id}`
- `GET /api/catalog` (any logged-in user) → `{ activePeriod, periods, categories: [CatalogCategory(id,
  name, type, maxPoints, rules[])] }` with enabled categories and rules only

- [ ] Tests: `activatingPeriodDeactivatesOthers`, `periodEndBeforeStartReturns400`,
  `deleteUsedPeriodReturns409`, `createCategoryAndRule`, `weightAboveOneReturns400`,
  `deleteUsedCategoryReturns409`, `disabledRuleHiddenFromCatalog`, `studentCanReadCatalog`,
  `studentCannotManageCategories`.
- [ ] Implement, `./mvnw test` green. Commit `feat(catalog): add period, category and rule management API`.

### Task 2: Student applications

**Files:** `common/ApplicationStatus` (add `canTransitionTo`), `service/DataScopeService`,
`dto/ApplicationRequest`, `dto/ApplicationView`, `dto/ApplicationDetail`, `service/ApplicationService`,
`controller/ApplicationController`; tests `common/ApplicationStatusTest`,
`controller/ApplicationControllerTest`.

**Interfaces — Produces:**
- `DataScopeService.checkClassAccess(LoginUser user, Long classId)` (403 when not allowed)
- `GET /api/applications/mine?status=&categoryId=&keyword=` → `List<ApplicationView>`
- `GET /api/applications/{id}` → `ApplicationDetail` (application, student and class names,
  attachments, review history with reviewer names)
- `POST /api/applications` (DRAFT), `PUT /api/applications/{id}` (body includes `version`),
  `DELETE /api/applications/{id}` (DRAFT only), `POST /api/applications/{id}/submit`

- [ ] Tests: `statusMachineAllowsOnlySpecTransitions`, `createDraft`, `pointsAboveCategoryMaxReturns400`,
  `ruleFromOtherCategoryReturns400`, `duplicateApplicationReturns409`, `editPendingApplicationReturns409`,
  `staleVersionReturns409`, `submitWithoutFileReturns400`, `submitWritesReviewRecord`,
  `resubmitReturnedApplication`, `studentCannotSeeOthersApplication`, `repSeesOwnClassOnly`,
  `advisorCannotCreateApplication`.
- [ ] Implement, run → green. Commit `feat(applications): add student application API with status rules`.

### Task 3: Attachments

**Files:** `config/UploadProperties`, `service/AttachmentService`, `controller/AttachmentController`,
`GlobalExceptionHandler` (`MaxUploadSizeExceededException` → 400); test `controller/AttachmentControllerTest`
(uses a temporary upload folder).

**Interfaces — Produces:**
- `POST /api/applications/{id}/attachments` (multipart `file`) → `Attachment`
- `GET /api/attachments/{id}` (inline, with the original file name), `DELETE /api/attachments/{id}`

- [ ] Tests: `uploadPdf`, `fakePdfIsRejected`, `wrongExtensionIsRejected`, `sixthFileIsRejected`,
  `uploadToPendingApplicationReturns409`, `ownerDownloadsFile`, `studentCannotDownloadOthersFile`,
  `repDownloadsOwnClassFile`, `deleteAttachment`.
- [ ] Implement, run → green. Commit `feat(applications): add proof file upload and download`.

### Task 4: Admin pages

**Files:** `components/ui/{table,dialog,alert-dialog,select,textarea,checkbox}.jsx`,
`components/ConfirmDialog.jsx`, `hooks/useApi.js`, `pages/admin/{Majors,Classes,Users,Categories,Periods}Page.jsx`.

- [ ] Each page lists, creates, edits and deletes through the API and shows server errors in a toast.
- [ ] Users page: filters, create/edit dialog (class field only for students and reps), password reset,
  advisor class assignment with checkboxes.
- [ ] Build and lint pass. Commit `feat(frontend): add admin pages for organization and catalog`.

### Task 5: Student pages

**Files:** `components/StatusBadge.jsx`, `pages/student/{MyApplications,ApplicationForm,ApplicationDetail}Page.jsx`.

- [ ] My Applications: filters, status badges (Draft grey, Pending blue, Returned amber, Rejected red,
  Approved green), Edit / Submit / Delete for editable rows.
- [ ] Form: category → rule select fills default points, max shown, proof file list with upload and
  remove, return comment shown when RETURNED, Save draft and Submit.
- [ ] Detail: fields, files, review history timeline.
- [ ] Browser check (Playwright) for admin and student flows; build and lint pass.
- [ ] Commit `feat(frontend): add student application pages`.

### Task 6: Docs

- [ ] Roadmap (Day 5 done) and README. Commit `docs: mark day 5 complete`.
