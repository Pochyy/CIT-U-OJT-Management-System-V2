# CIT-U OJT Management System — V2 Audit & Roadmap

> **Status:** Audit complete. Phase 1 not started.
> **Audited branch:** `Final`
> **Audited commit:** `0bcda61efb6950ea37b383d4f2da125d528729a1` — *Add verification-backed registration workflow*
> **V2 branch:** `v2` (orphan, single commit containing this document)
> **Audit date:** 2026-11-25
> **Method:** static deep audit — every page, controller, service, repository, entity, DTO, SQL script and build file read; backend endpoint inventory diffed against every frontend call site. No application boot; runtime-only risks are reported as code-path findings with exact lines.

---

## 0. Ground Truth & Preservation Record

### Branch inventory at audit time

| Ref | SHA | Touched? |
|---|---|---|
| `origin/master` (default) | `b406847ce24b0e761059b6feefe95e95c44760ac` | No |
| `origin/Final` | `0bcda61efb6950ea37b383d4f2da125d528729a1` | No — inspected detached |
| `origin/AdlawanMaster` | `a77c66897c4f8124d76a7dc4f4b9bff92d67fea9` | No |
| `origin/Incomplete` | `f46835fefec27143b4d943230fa4cca324493fd6` | No |
| `origin/LariosaBranch` | `8af6a37c09d270c8c7a101f6d92b9bf48071501a` | No |
| `origin/LoquillanoBranch` | `ec2a783d7da91d5bc89a11a4bac135b5f0e528cf` | No |
| `origin/Villaceran-master` | `1e16cb41806e41e951f74bcdf6a57b05a2492b3d` | No |

- `master` remains the repository default. It was never checked out for writing.
- `Final` was inspected with `git switch --detach origin/Final`; no local branch was created and no commit was made on it.
- `v2` was created with `git switch --orphan v2`; the index and worktree were emptied before this file was added. `v2` shares no history with V1.
- Nothing was pushed. The remote is untouched.
- The three PDFs under `backend/uploads/verification/` are tracked by Git on `Final` (privacy exposure) and are intentionally absent from `v2`.

### V1 size

| Area | Files | Lines |
|---|---:|---:|
| Frontend (`src/**/*.js[x]`) | 90 | 14,040 |
| Backend (`backend/src/main/java`) | 83 | 4,576 |
| Controllers / services / entities / DTOs | 15 / 11 / 15 / 26 | — |
| Backend API endpoints | 57 (+1 test route) | — |
| Automated tests | 1 context-load test + CRA stub | — |

---

## 1. Executive Summary

### Verdict

V1 is a **credible UI prototype with a real but fragile functional core**, not a deployable system. The team built working flows for registration, login, internship posting, application submission, attendance clock-in/out, notifications and document review. However:

- **Every API is public.** `SecurityConfig.java:46` permits `/api/**`; there is no token, no session, no `@PreAuthorize`, no principal. The frontend's `localStorage` identity is the only "auth".
- **Authorization does not exist at the object level.** Any caller can read or mutate any student, company, application, attendance row, notification or document by changing an ID in the URL.
- **The data layer is duplicated.** `users` vs `user_accounts`, `students` vs `student_profiles`, `companies` vs `company_profiles`. Raw JDBC writes across five tables per verification action with no transaction. `ddl-auto=update` plus a non-idempotent ad-hoc SQL script mutate the schema on every boot.
- **Four headline features are mocked:** messaging (all three portals), announcements, coordinator notifications, and certificates. None has an entity, controller or migration.
- **Two disconnected requirement pipelines exist.** Student uploads go to `requirement_submissions`; the coordinator verifies `document_submissions`. A student's uploaded requirement is never visible to the coordinator.
- **Only 16 of 66 tracked capabilities (24%) are wired end-to-end.** 23 are partial, 7 are mocked, 20 are missing.

### Headline numbers

| Status | Count | Share |
|---|---:|---:|
| ✅ Wired end-to-end | 16 | 24% |
| 🟡 Partial / fragile | 23 | 35% |
| 🔴 Mock / UI-only | 7 | 11% |
| ⚫ Missing | 20 | 30% |
| **Total capabilities** | **66** | **100%** |

### Top 10 risks (ranked)

1. **No authentication or authorization.** `SecurityConfig.java:46`, `Login.jsx:216-235`, `RouteFile.jsx:20-51`. Identity and role are client-controlled strings; role escalation is a one-line devtools edit.
2. **IDOR on every resource.** Endpoints accept raw `studentId`, `companyId`, `applicationId`, `userId` and `notificationId` with no ownership check — e.g. `StudentController.java:20-30`, `CompanyController.java:20-30`, `AttendanceController.java:44-76`, `NotificationController.java:19-51`.
3. **Dual schema + non-transactional fan-out.** `VerificationController.java:78-192` writes `student_profiles`, `user_accounts`, `students`, `users`, `companies` and `company_verification` sequentially with no `@Transactional`; partial failure corrupts state.
4. **Hard-deleting applications.** `ApplicationService.java:109-111` deletes the row on "reject", destroying history and orphaning notifications.
5. **Slot oversell and duplicate applications.** No unique `(student_id, internship_id)`, no version/lock, and slots are decremented at application time in `ApplicationService.java:127-132`.
6. **Student documents never reach verification.** `RequirementService.java:61-81` writes `requirement_submissions`; `VerificationController.java:41-45` reads `document_submissions`.
7. **Unsafe file handling and storage.** Local disk with unsanitized names (`CompanyVerificationController.java:165-175`), DB `LONGBLOB` (`RequirementSubmission.java:34-36`), server paths leaked in JSON, PDFs committed to Git, no download endpoint.
8. **Mock features presented as real.** Messaging, announcements, coordinator notifications and certificates look functional but persist nothing (`MessageData.js:1`, `Announcementpage.jsx:60-85`, `Notifications.jsx:4-53`, `certificates/certificateGenerator.js:22-95`).
9. **Secrets and default credentials in the repo.** `application.properties:4-6` (`root/root`) and `DataInitializer.java:28` (`coordinator@citu.edu` / `123456`).
10. **Coordinator views cannot be trusted.** Seeded fake stats (`DataInitializer.java:43-45`), hardcoded activity (`CoordinatorService.java:33-40`), blank student names (`AttendanceService.java:74-75`), zeroed hours (`CoordinatorStudentController.java:65-66`).

### What is worth salvaging

- The **domain model concept** (users, students, companies, internships, applications, attendance, documents, notifications) is sound.
- The **UI information architecture and visual direction** (maroon/gold CIT-U theme, sidebar, tables, cards) are reusable as design intent.
- The **working flows** (posting → apply → shortlist/accept; clock-in/out; verification review) are valid product requirements and should be preserved as acceptance criteria.
- Everything at the infrastructure layer (security, persistence, build tooling, routing, mock data) should be rebuilt, not patched.

---

## 2. Audit Method & Evidence Base

1. Enumerated every route by regex over all 57 `@RequestMapping`/`@GetMapping`/`@PostMapping`/`@PutMapping`/`@PatchMapping`/`@DeleteMapping` annotations.
2. Enumerated every frontend call site (`fetch`, API helper modules, `localStorage` reads).
3. Traced each UI entry → call site → controller → service → repository → table.
4. Inspected entities for constraints (`@Table(uniqueConstraints=...)`, `@Version`, nullability, FK mapping).
5. Inspected `pom.xml`, `package.json`, `application.properties`, `verification_tables.sql`, `.gitignore` and Git-tracked binaries.
6. Ran no application; conclusions that depend on runtime behaviour (races, lazy loading) are marked as code-path findings.

**Caveat:** this audit does not cover visual rendering, browser compatibility, or database contents beyond the schema definitions. Those require the Phase 1 test harness.

---

## 3. Feature Completeness Matrix

**Legend:** ✅ Wired end-to-end · 🟡 Partial / fragile / semantically wrong · 🔴 Mock / UI-only · ⚫ Missing

### 3.1 Authentication, session & access control

| ID | Capability | UI entry | Backend / storage | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-01 | Student registration | `Register.jsx:380` | `AuthController.java:21` → `AuthService.java:37` | 🟡 | No `@Valid`, no transaction, no password policy; creates a second mirror account (`VerificationQueueService.java:21-29`). |
| F-02 | Company registration | `Register.jsx:413` | `AuthService.java:62` | 🟡 | Required documents are listed but have no file inputs (`Register.jsx:594-604`); placeholder submissions auto-created (`VerificationQueueService.java:171-209`). |
| F-03 | Coordinator registration | — | — | ⚫ | Only a seeded account (`DataInitializer.java:24-47`). No endpoint, no invite flow. |
| F-04 | Login | `Login.jsx:199` | `AuthController.java:35` → `AuthService.java:89` | 🟡 | Returns a profile object, not a token or cookie. No lockout, no rate limit. |
| F-05 | Logout / session expiry | `MotherScreen.jsx:64-70` | — | 🟡 | Clears `localStorage` only; no server-side revocation, no expiry. |
| F-06 | Route protection & RBAC | `RouteFile.jsx:20-51` | `SecurityConfig.java:46` | ⚫ | Every route is reachable; role only selects sidebar links (`MotherScreen.jsx:54-57`). |
| F-07 | Password reset / change | — | — | ⚫ | No flow, no token, no email. |

### 3.2 Verification & documents

| ID | Capability | UI entry | Backend / storage | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-08 | Verification queue load | `VerificationContext.jsx:37` | `VerificationController.java:39-60` | ✅ | Raw JDBC over two views; works. |
| F-09 | Student document review | `VerificationContext.jsx:60` | `VerificationController.java:62-68` | 🟡 | Six raw SQL writes, no transaction, attributed to a fake system user (`:232-247`). |
| F-10 | Company document review | `VerificationContext.jsx:61` | `VerificationController.java:70-76` | 🟡 | Same fan-out; no optimistic locking; two reviewers can race. |
| F-11 | Company document submission | `VerificationForm.jsx:81` | `CompanyVerificationController.java:56-99` | 🟡 | Local disk (`:165-175`); no MIME/size validation beyond 10 MB; no virus scan; no download. |
| F-12 | Company verification status | `VerificationForm.jsx:35` | `CompanyVerificationController.java:101-110` | ✅ | Latest record by date. |
| F-13 | Student requirement upload | `RequirementsPage.jsx:100` | `RequirementController.java:32` → `RequirementService.java:61` | 🟡 | Stores bytes in `LONGBLOB`; sets `Completed` immediately with no review; no ownership check. |
| F-14 | Coordinator sees student uploads | `StudentRequirmentVerification.jsx` | `VerificationController.java:41-45` | ⚫ | Reads `document_submissions`; uploads write `requirement_submissions` (`RequirementSubmission.java:7-10`). Pipelines are disconnected. |
| F-15 | Document preview / download | Verification modals | — | ⚫ | Server paths are returned (`VerificationController.java:337`) but no endpoint serves them; UI renders text only (`StudentRequirmentVerification.jsx:56`). |

### 3.3 Internships, slots & applications

| ID | Capability | UI entry | Backend / storage | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-16 | Company creates posting | `CreateInternship.jsx` (918 LOC) | `InternshipController.java:25` → `InternshipService.java:34` | ✅ | Validated in service (`:155-191`), not via DTO annotations. |
| F-17 | Company lists postings | `InternshipListings.jsx` | `InternshipController.java:33` | ✅ | Live application counts via `countByInternship_Id`. |
| F-18 | Edit posting | — | `InternshipController.java:57` | ⚫ | Backend PUT exists; no UI or API helper calls it. |
| F-19 | Open / close posting | `InternshipListings.jsx` | `InternshipController.java:64` | ✅ | Status is a free string, not an enum (`Internship.java:60`). |
| F-20 | Delete posting | `InternshipListings.jsx` | `InternshipController.java:78` → `InternshipService.java:126` | 🟡 | No ownership check; FK behaviour with existing applications is undefined. |
| F-21 | Student browses open postings | `OpportunitiesPage.jsx:126` | `InternshipController.java:45` | ✅ | Returns all open postings, unpaginated. |
| F-22 | Search / filter | `OpportunitiesPage.jsx:148-161` | — | 🟡 | Client-side only; no server query, no debounce. |
| F-23 | Pagination | — | — | ⚫ | All list endpoints return full tables. |
| F-24 | Student applies | `ApplicationsStore.js:33` | `ApplicationController.java:48` → `ApplicationService.java:113` | ✅ | Works, but see F-25/F-26. |
| F-25 | Duplicate application guard | — | `Application.java:10` | ⚫ | No unique `(student_id, internship_id)`; service never checks existing applications. |
| F-26 | Slot management | `SlotManagement.jsx:105-148` | `InternshipController.java:71` | 🟡 | UI derives `taken = min(applicationsCount, availableSlots)`; editing overwrites absolute availability; no capacity model. |
| F-27 | Company application list | `ApplicationList.jsx:64` | `ApplicationController.java:43` | ✅ | Works. |
| F-28 | Applicant detail | `ApplicantDetails.jsx` | `ApplicationsStore.js:15-18` | 🟡 | Fetches **all** applications then filters in the browser; leaks other companies' data. |
| F-29 | Shortlist / accept | `Shortlisted.jsx:55` | `ApplicationsStore.js:26` | ✅ | No transition validation; any status can be set. |
| F-30 | Reject applicant | `ApplicantDetails.jsx:59` | `ApplicationService.java:109-111` | 🟡 | Hard `DELETE`; destroys audit trail and related history. |
| F-31 | Company shortlisted page | `Shortlisted.jsx:40` | `ApplicationsStore.js:3-7` | 🟡 | Calls global `getAllApplicants()`; shows every company's applicants. |
| F-32 | Certificates | `Certificates.jsx` | `certificateGenerator.js` | 🔴 | Canvas PNG generated client-side; fake seeded issued list (`Certificates.jsx:6-28`); nothing persisted. |

### 3.4 Attendance & progress

| ID | Capability | UI entry | Backend / storage | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-33 | Student time-in / time-out | `Attendancepage.jsx:146,168` | `AttendanceController.java:64,73` → `AttendanceService.java:145-197` | ✅ | Check-then-act without lock or unique constraint; concurrent double clock-in possible. |
| F-34 | Attendance summary | `Attendancepage.jsx:105` | `AttendanceController.java:44` | 🟡 | 486-hour target hardcoded (`AttendanceService.java:30`); `daysAbsent` can never be non-zero (`:97-112`). |
| F-35 | Recent attendance records | `Attendancepage.jsx:109` | `AttendanceController.java:54` | ✅ | Works. |
| F-36 | Coordinator progress monitoring | `ProgressMonitoring.jsx:126` | `AttendanceController.java:30` | 🟡 | Backend returns `""` for student number and name (`AttendanceService.java:74-75`); dummy rows render until/unless the fetch succeeds (`ProgressMonitoring.jsx:72-118`). |
| F-37 | Per-student attendance detail | `AttendanceDetail.jsx` | — | 🟡 | Frontend-only re-shaping of the weekly payload; no dedicated endpoint. |
| F-38 | CSV export | `ProgressMonitoring.jsx:146-169` | — | ✅ | Client-side; fine for current volume. |
| F-39 | Absence capture | — | — | ⚫ | Rows exist only after clock-in; no absence job, no leave model. |
| F-40 | Configurable required hours | — | — | ⚫ | No field on `Internship` or `Application`; constant in service. |

### 3.5 Messaging

| ID | Capability | UI entry | Backend | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-41 | Student chat | `MessagesPage.jsx` | — | 🔴 | `MOCK_THREADS` / `MOCK_MESSAGES` (`:120`, `:247`); send only logs to console (`:334-339`). |
| F-42 | Company chat | `Messages.jsx` | — | 🔴 | In-memory `MessageData.js:1`; state only (`Messages.jsx:9`). |
| F-43 | Coordinator chat | `Messaging.jsx` | — | 🔴 | In-memory `initialConversations` (`:4`, `:95`). |
| F-44 | Messaging backend | — | — | ⚫ | No entity, repository, controller or table. |

### 3.6 Announcements

| ID | Capability | UI entry | Backend | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-45 | Student announcements | `Announcementpage.jsx` | — | 🔴 | Hardcoded array (`:60-85`); `isLoading` pinned to `false` (`:88`). |
| F-46 | Coordinator authors announcements | — | — | ⚫ | No compose screen anywhere. |
| F-47 | Announcements backend | — | — | ⚫ | No entity, repository, controller or table. |

### 3.7 Notifications

| ID | Capability | UI entry | Backend | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-48 | Student notifications | `NotificationsPage.jsx:45,56` | `NotificationController.java:19-46` | ✅ | Works; unpaginated; no ownership check on `userId`. |
| F-49 | Company notifications | `notificationService.js:5-51` | `NotificationController.java:19-51` | ✅ | Works. |
| F-50 | Coordinator notifications | `Notifications.jsx` | — | 🔴 | Six hardcoded items (`:4-53`); state only (`:56`). |
| F-51 | Automated notification triggers | — | `ApplicationService.java:97,145` | 🟡 | Only "application status" and "new applicant"; verification, announcements, deadlines, certificates absent. |

### 3.8 Profiles

| ID | Capability | UI entry | Backend | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-52 | Student profile | `ProfilePage.jsx:307-327` | `StudentController.java:20-30` | ✅ | No email uniqueness check → 500 on duplicate (`StudentService.java:36`). |
| F-53 | Company profile | `Companyprofile.jsx:57,117` | `CompanyController.java:20-30` | ✅ | Sends `credentials: "include"` to a stateless API (`:58`) — dead/misleading. |
| F-54 | Separate company edit page | `EditProfile.jsx` | `CompanyController.java` | 🟡 | Calls `GET /api/company` with no `userId` (`:46`) → 404/405; route still exposed (`MotherScreen.jsx:403`). |
| F-55 | Coordinator profile | `CoordinatorProfile.jsx:122-185` | `CoordinatorController.java:23-35` | 🟡 | Always edits the **first** coordinator (`CoordinatorService.java:73-76`); seeded fake stats (`DataInitializer.java:43-45`); hardcoded activity (`CoordinatorService.java:33-40`). |
| F-56 | Avatar / profile photo | — | — | ⚫ | Upload commented out (`CoordinatorProfile.jsx:179`); no storage. |

### 3.9 Coordinator management

| ID | Capability | UI entry | Backend | Status | Evidence & gap |
|---|---|---|---|---|---|
| F-57 | Student management | `StudentManagement.jsx:32-92` | `CoordinatorStudentController.java:36-72` | 🟡 | Dummy rows seeded (`:32-78`); backend returns `hoursCompleted=0`, `requiredHours=0` (`:65-66`); `Integer.parseInt(yearLevel)` throws on "4th Year" (`:47`). |
| F-58 | Company management | `CompanyManagement.jsx:30-77` | `CoordinatorCompanyController.java:42-92` | 🟡 | Dummy rows; "filled" = sum of `applicationsCount`, "total" = sum of **available** slots (`:57-67`); no UI to change verification status. |
| F-59 | Coordinator dashboard / activity | `CoordinatorProfile.jsx:147` | `CoordinatorService.java:33-40` | 🔴 | Hardcoded activity feed with fake names and relative times. |

### 3.10 Engineering operations

| ID | Capability | Evidence | Status | Gap |
|---|---|---|---|---|
| F-60 | Automated tests | `BackendApplicationTests.java:9-13` | ⚫ | One context-load test; no service, controller, repository or E2E tests. |
| F-61 | API documentation | `pom.xml` | ⚫ | No springdoc/OpenAPI. |
| F-62 | CI/CD | repo root | ⚫ | No workflows, no Docker, no compose. |
| F-63 | Versioned migrations | `application.properties:9,15-17`; `verification_tables.sql` | ⚫ | `ddl-auto=update` + `spring.sql.init.mode=always`; `ALTER TABLE ... ADD COLUMN` without `IF NOT EXISTS` (`:62-69`) fails on every restart and is swallowed by `continue-on-error=true`. |
| F-64 | Secrets management | `application.properties:4-6`; `DataInitializer.java:28` | ⚫ | DB credentials and a default coordinator password committed. |
| F-65 | File storage | `CompanyVerificationController.java:165-175`; `RequirementSubmission.java:34-36`; `backend/uploads/**` | 🟡 | Three inconsistent strategies: local disk, DB blob, and Git-tracked PDFs. |
| F-66 | Admin portal | `verification_tables.sql:16` | ⚫ | `ADMIN` role exists in SQL enum; no entity role, UI or endpoint. |

### 3.11 Roll-up by module

| Module | ✅ | 🟡 | 🔴 | ⚫ | Total |
|---|---:|---:|---:|---:|---:|
| Auth & access | 0 | 4 | 0 | 3 | 7 |
| Verification | 2 | 4 | 0 | 2 | 8 |
| Internships & applications | 7 | 6 | 1 | 3 | 17 |
| Attendance & progress | 3 | 3 | 0 | 2 | 8 |
| Messaging | 0 | 0 | 3 | 1 | 4 |
| Announcements | 0 | 0 | 1 | 2 | 3 |
| Notifications | 2 | 1 | 1 | 0 | 4 |
| Profiles | 2 | 2 | 0 | 1 | 5 |
| Coordinator management | 0 | 2 | 1 | 0 | 3 |
| Engineering operations | 0 | 1 | 0 | 6 | 7 |
| **Total** | **16** | **23** | **7** | **20** | **66** |

---

## 4. Deep Findings

### 4.1 Build & tooling

| Finding | Evidence |
|---|---|
| Create React App is the build system; it is deprecated and unmaintained. | `package.json:14,17-21` (`react-scripts 5.0.1`) |
| JavaScript only; no type system, no path aliases, no lint config beyond CRA defaults. | `package.json:23-28`; 90 `.js/.jsx` files |
| Two dead entry points and a dead route tree. | `index.js:4,13` imports `App` but renders `RouteFile`; `App.js` is the CRA starter; `App.jsx` imports a non-existent `./Components Folder/MotherScreen/MotherScreen`; `MainContent.jsx:9` imports a non-existent `Verification/VerificationStatus` and is never mounted |
| No state management or server-state library; every page hand-rolls `useEffect` + `fetch` + three booleans, with inconsistent cleanup and no cache. | `ProgressMonitoring.jsx:122-137`, `StudentManagement.jsx:83-92`, `Attendancepage.jsx:67-139` |
| No design system; inline style objects dominate, including 100+ line style maps per page. | `Login.jsx:9-183`, `Register.jsx:14-335`, `MotherScreen.jsx:75-361` |
| No environment strategy; `localhost:8080` is hardcoded in 20+ files, sometimes behind `REACT_APP_API_BASE_URL`, sometimes not. | `Attendancepage.jsx:25`, `ProfilePage.jsx:307`, `ApplicationsStore.js:1`, `AttendanceController` etc. |
| Backend is Spring Boot 4.1.0 on Java 17 with Boot-4 starter names; not the older stack the brief assumed, but no OpenAPI, no validation starter, no Flyway. | `pom.xml:7-8,30,44-46` |
| README is untouched CRA boilerplate; no setup, schema, seed or run instructions. | `README.md:1-70` |
| Repository contains a nested empty gitlink `citumanagementsystem` and committed PDFs. | `git ls-tree origin/Final`; `backend/uploads/verification/*.pdf` |

### 4.2 Security & access control

| Finding | Evidence |
|---|---|
| All API routes are public. | `SecurityConfig.java:45-48` |
| CSRF disabled while CORS allows credentials; no authentication filter is registered. | `SecurityConfig.java:42-44` |
| Login returns a `UserResponse`; no JWT, opaque token, session or cookie is issued. | `AuthController.java:35-39`; `AuthService.java:122` |
| The client stores `userId`, `role`, `studentId`, `companyId` in `localStorage` and trusts them for every request and redirect. | `Login.jsx:216-235`; `MotherScreen.jsx:54`; `ProfilePage.jsx:353`; `Attendancepage.jsx:30` |
| Role-based redirect is client-side only; any user can open any portal URL. | `Login.jsx:238-252`; `RouteFile.jsx:36-39` |
| No service uses `Principal`, `@AuthenticationPrincipal` or `@PreAuthorize`. | grep across `backend/src/main/java` returned zero hits |
| Object-level authorization is absent: student IDs, company IDs, application IDs and notification IDs are taken from the path/body. | `StudentController.java:20-30`, `CompanyController.java:20-30`, `AttendanceController.java:44-76`, `NotificationController.java:19-51`, `ApplicationController.java:28-60` |
| The company shortlist and certificate screens read the **global** application list. | `ApplicationsStore.js:3-7`; `Shortlisted.jsx:40`; `Certificates.jsx:54` |
| Verification writes are attributed to a fabricated "system" coordinator with a non-BCrypt password hash. | `VerificationController.java:232-247` |
| Any user record can be listed, mutated or deleted through an unauthenticated CRUD controller. | `UserController.java:23-46` |
| Default coordinator credentials are seeded and documented in code. | `DataInitializer.java:24-28` |
| CORS is `localhost:*` with credentials. | `SecurityConfig.java:27-36` |

### 4.3 Data model & integrity

| Finding | Evidence |
|---|---|
| Three entities are duplicated across two schemas. | `users` (`User.java:12`) vs `user_accounts` (`verification_tables.sql:12`); `students` (`Student.java:7`) vs `student_profiles` (`:22`); `companies` (`Company.java:15`) vs `company_profiles` (`:41`) |
| The mirror tables are joined to the primary tables by **string email / student number**, not by FK. | `VerificationController.java:125-143,168-191`; `VerificationQueueService.java:50-79` |
| Two user rows are created per registration: the real `users` row and a mirror `user_accounts` row with a synthetic email and fake password hash. | `VerificationQueueService.java:21-29,131-148` |
| Document ownership is split across two FK columns with a CHECK constraint, while student/company identity also exists in the primary tables. | `verification_tables.sql:82-115` |
| No unique constraint on applications, so a student can apply repeatedly. | `Application.java:10-23` |
| No unique constraint on attendance `(application_id, date)`. | `Attendance.java:15-26` |
| No version/optimistic-lock column on `Internship` or `Application`. | `Internship.java:16-67`; `Application.java:10-40` |
| Slot arithmetic is read-modify-write outside a transaction. | `ApplicationService.java:127-132` |
| Status values are free strings with magic casing (`"Accepted"`, `"Open"`, `"Close"`, `"Completed"`), compared with `equals`. | `Application.java:25`; `Internship.java:60`; `ApplicationService.java:25,228-233` |
| Verification fan-out spans six tables with no transaction. | `VerificationController.java:78-192` |
| `VerificationQueueService` uses `LAST_INSERT_ID()` and raw SQL from a service, with no transaction around registration + queue creation. | `VerificationQueueService.java:304-310`; `AuthService.java:37-59` |
| `GET /api/requirements/student/{id}` performs writes (creates missing submissions). | `RequirementService.java:39-51` |
| `CoordinatorStudentController` parses a free-text year level into an int and returns 0 hours. | `CoordinatorStudentController.java:47,65-66` |
| Company "slots filled" sums pending applications; "slots total" sums remaining availability. | `CoordinatorCompanyController.java:57-67` |

### 4.4 Backend architecture & layering

| Finding | Evidence |
|---|---|
| A 326-line controller embeds SQL, view mapping, business rules and multi-table writes. | `VerificationController.java:26-364` |
| A service embeds 314 lines of raw JDBC and mirror-schema management. | `VerificationQueueService.java:13-361` |
| No `@RestControllerAdvice`; errors surface as default Spring 500 bodies, and many services throw `RuntimeException`. | `CompanyVerificationController.java:69,123`; `ApplicationService.java:83,115`; `NotificationService.java:31` |
| No `@Valid` anywhere; DTOs have no Bean Validation annotations. | `AuthController.java:22,29,36`; `CreateInternshipRequest.java`; `LoginRequest.java` |
| Entities are used directly as request/response bodies, including mass-assignment risk. | `CompanyController.java:20-30`; `NotificationController.java:20-51` |
| Transactions are present only in `InternshipService` and `StudentService`. | grep `@Transactional` |
| `UserService` exposes password-bearing entities indirectly and performs unchecked deletes. | `UserService.java:23-53` |
| Notifications are queried by arbitrary `userId`, unpaginated, with no ownership check. | `NotificationController.java:19-51` |
| No pagination, sorting or filtering anywhere; all list endpoints return full tables. | `ApplicationController.java:23-46`; `InternshipController.java:33-48` |
| `System.out.println` is used for request tracing. | `CompanyController.java:29` |
| OpenAPI, health checks, metrics and structured logging are absent. | `pom.xml` |

### 4.5 Storage & secrets

| Finding | Evidence |
|---|---|
| Company verification PDFs are written to `uploads/verification` on the application host. | `CompanyVerificationController.java:45-46,165-175` |
| Filenames are `UUID + "_" + originalName` with no sanitization, content-type allowlist or malware scan. | `:170-173` |
| Absolute/local storage paths are returned to the browser in JSON. | `VerificationController.java:337,359` |
| Student requirement files are stored as `LONGBLOB` in MySQL. | `RequirementSubmission.java:34-36`; `RequirementService.java:67` |
| Three verification PDFs are committed to Git. | `backend/uploads/verification/` |
| DB credentials are committed (`root/root`). | `application.properties:4-6` |
| No storage abstraction; swapping to S3 requires rewriting controllers. | — |

### 4.6 Frontend architecture, routing & UX

| Finding | Evidence |
|---|---|
| Routes are a mix of `/Page/...`, `/component-1..10`, `/student/*` and `/coordinator/*`; there is no canonical scheme. | `RouteFile.jsx:23-39`; `MotherScreen.jsx:398-556`; `sidebarLinks.jsx:16-32` |
| The catch-all route renders the shell for any URL, so unknown paths are not 404s. | `RouteFile.jsx:36-39` |
| `MainContent.jsx` is a second, broken route tree with imports of non-existent files. | `MainContent.jsx:9,51-76` |
| `App.jsx` imports a non-existent path; `App.js` is the CRA starter; neither is rendered. | `App.jsx:6`; `App.js:1-25`; `index.js:4,13` |
| Role is read from `localStorage` on every shell render; the hardcoded name "Juan dela Cruz" is shown to every user. | `MotherScreen.jsx:54,257` |
| Gigantic components mix layout, data access, validation and presentation. | `CreateInternship.jsx` (918), `ProfilePage.jsx` (649), `Register.jsx` (647), `Messaging.jsx` (548), `MotherScreen.jsx` (513), `ApplicantDetails.jsx` (512), `Companyprofile.jsx` (473), `Certificates.jsx` (465), `MessagesPage.jsx` (449), `Attendancepage.jsx` (444) |
| Duplicate components exist for the same concepts (two `Messages`, two `Notifications`, two `MessageBubble`). | `Company/Messages`, `CoordinatorFolder/Messaging-Page`, `StudentFolder/MessagesPage` |
| Loading/error/empty states are inconsistent; some pages show mock data while "loading", others render nothing. | `ProgressMonitoring.jsx:72-137`; `StudentManagement.jsx:32-92`; `Announcementpage.jsx:88` |
| No accessibility baseline: clickable `<div>`s, icon-only buttons without labels, tables without captions. | `Register.jsx:478,484`; `Shortlisted.jsx:78` |
| No responsive strategy; fixed percentage widths and `100vh` overflow-hidden shells. | `MotherScreen.jsx:86-108,366-389` |

### 4.7 Feature-specific

**Verification.** The review pipeline works but is unsafe: a 326-line controller writes six tables without a transaction; every action is attributed to a fabricated reviewer; there is no optimistic lock, so two coordinators can overwrite each other. The student requirement upload path is a parallel system the coordinator never sees (F-14). Company registration claims documents are required but provides no inputs (F-02).

**Internships & applications.** The core flow works. However, slots are decremented when an application is submitted rather than when it is accepted, so a single popular posting can exhaust availability with pending applicants. There is no duplicate-application guard. Rejection hard-deletes the application. The shortlist and certificate screens leak the global application list. Editing a posting is impossible from the UI.

**Attendance.** Clock-in/out works for the happy path, but there is a check-then-act race, no unique constraint, no timezone strategy, no absence model, and a hardcoded 486-hour target. The coordinator's weekly view receives blank student identifiers from the backend and silently falls back to fabricated rows.

**Messaging.** All three portals are in-memory mocks. There is no entity, table, controller or websocket. The student composer logs to console; the company and coordinator screens mutate local state only.

**Announcements.** Student page is a hardcoded array. There is no authoring screen and no backend.

**Certificates.** Certificates are canvas PNGs generated in the browser from manually typed data, with a fake seeded issued list. Nothing is persisted or verifiable.

**Notifications.** Student and company notifications are genuinely wired and are the best-integrated feature in V1. Coordinator notifications ignore the backend entirely. Triggers cover only two events.

---

## 5. Improvement Backlog

Priority: **P0** = security/data-integrity blocker; **P1** = architecture/correctness; **P2** = feature completion/UX; **P3** = quality/operations.
Effort: **S** ≤ 1 day · **M** 2–4 days · **L** 1–2 weeks.

### P0 — must land before any feature work

| ID | Area | Problem & evidence | Required change | Acceptance criteria | Effort | Phase |
|---|---|---|---|---|---|---|
| SEC-01 | Auth | No token/session; login returns a profile (`AuthService.java:122`); all APIs open (`SecurityConfig.java:46`). | Stateless JWT access token (15 min) + rotating refresh token in an httpOnly `Secure` `SameSite=Lax` cookie; hashed refresh tokens in DB; `/auth/refresh`, `/auth/logout`. | Unauthenticated request to any non-auth endpoint → 401; expired access token refreshes once; logout revokes refresh; no credentials in `localStorage`. | L | 1 |
| SEC-02 | AuthZ | Every endpoint trusts path IDs (`StudentController.java:20`, `AttendanceController.java:44`, `NotificationController.java:19`). | `@PreAuthorize` per role + `CurrentUser` principal + repository queries scoped to the principal; replace public ID paths with `/me` and coordinator-scoped routes. | A student cannot read/modify another student's profile, application, attendance or notification (integration tests per resource). | L | 1–2 |
| SEC-03 | Client identity | Role/user identity read from `localStorage` (`Login.jsx:216-235`, `MotherScreen.jsx:54`). | Remove identity from `localStorage`; hydrate from `/auth/me`; keep access token in memory only; route guards derive role from server response. | Editing `localStorage` cannot change role or viewed data; refresh restores session from cookie. | M | 1 |
| SEC-04 | Secrets | DB `root/root` and seeded password committed (`application.properties:4-6`, `DataInitializer.java:28`). | Externalize to env vars / `.env` (gitignored) + `application-{dev,prod}.yml`; force coordinator password change; add `.env.example`; rotate any exposed credentials. | `git grep -i "password"` returns no real secret; app boots from env; seeded account requires reset. | S | 1 |
| SEC-05 | Verification identity | Status changes attributed to `system.verifier@cit.local` (`VerificationController.java:232-247`). | Use the authenticated coordinator; store `reviewed_by`; forbid synthetic users. | Review rows reference the real coordinator; no system user is created. | S | 2 |
| SEC-06 | Users API | Unauthenticated list/update/delete of any user (`UserController.java:23-46`). | Remove or admin-gate; never expose password/role mutation. | Only `ADMIN` can list users; no endpoint accepts arbitrary role changes. | S | 1 |
| DB-01 | Schema | Duplicated schemas (`users`/`user_accounts`, `students`/`student_profiles`, `companies`/`company_profiles`). | Single canonical schema: `users` + 1:1 `student_profiles`/`company_profiles`/`coordinators`; drop mirror tables and string-join hacks. | One user row per account; all FKs point at canonical tables; no query joins on email/student number. | L | 1 |
| DB-02 | Constraints | No unique application or attendance; no version columns. | `UNIQUE(student_id, internship_id)`, `UNIQUE(application_id, work_date)`, `UNIQUE(owner_type, owner_id, document_type_id)`, `@Version` on mutable aggregates, NOT NULL + FK on all relations. | Duplicate insert fails with 409; concurrent updates detect conflict. | M | 1 |
| DB-03 | Transactions | Multi-write flows have no boundary (`AuthService.java:37`, `VerificationController.java:78`, `ApplicationService.java:81`). | `@Transactional` on every mutating service method; publish notifications via `@TransactionalEventListener(AFTER_COMMIT)` where appropriate. | Fault injection mid-flow leaves no partial rows. | M | 1–2 |
| OJT-01 | Slots | Slots decremented on apply, read-modify-write (`ApplicationService.java:127-132`). | Capacity = `total_slots`; increment `accepted_count` only on acceptance inside a transaction with `SELECT ... FOR UPDATE` (or `@Version` + retry); reject when full. | 50 concurrent accepts for 5 slots → exactly 5 accepted; availability cannot go negative. | M | 3 |
| OJT-02 | Applications | Reject hard-deletes (`ApplicationService.java:109-111`); any status transition allowed. | Explicit state machine (`SUBMITTED → SHORTLISTED → ACCEPTED/REJECTED/WITHDRAWN`), soft delete, `decided_at/by`, transition guard. | Invalid transition → 409; rejected rows retained and auditable. | M | 3 |
| VER-01 | Documents | Two disconnected pipelines (F-14); auto-`Completed` on upload (`RequirementService.java:76`). | One `documents` model and one upload endpoint; status starts `PENDING`; coordinator review drives `VERIFIED/REJECTED`; student sees reason. | Student upload appears in coordinator queue within one query; status only changes via review. | L | 2 |
| STO-01 | Files | Local disk + `LONGBLOB` + Git PDFs (`CompanyVerificationController.java:165`, `RequirementSubmission.java:34`). | `StorageService` port with local (dev) and S3 (prod) adapters; private bucket, presigned download, MIME/size allowlist, checksum, optional AV hook; purge PDFs from Git. | No binary in DB or Git; upload returns opaque key; download requires auth + short-lived URL. | L | 2 |
| API-01 | Errors/validation | No `@Valid`, no `@RestControllerAdvice`; `RuntimeException` → 500. | Bean Validation on all request DTOs; RFC 9457 `ProblemDetail`; map 400/401/403/404/409/422; no stack traces. | Malformed payload → 400 with field errors; domain conflicts → 409; consistent error shape. | M | 1 |

### P1 — architecture and correctness

| ID | Area | Problem & evidence | Required change | Acceptance criteria | Effort | Phase |
|---|---|---|---|---|---|---|
| ARCH-01 | Layering | `JdbcTemplate` in controller/service (`VerificationController.java:33`, `VerificationQueueService.java:15`). | Controller → service → repository only; delete raw JDBC; use JPA/derived queries or explicit `@Query`. | No `JdbcTemplate` outside reporting adapters; controller LOC < 120. | L | 2 |
| ARCH-02 | DTOs | Entities as request/response (`CompanyController.java:28`, `NotificationController.java:20`). | Request/response records; MapStruct or explicit mappers; never serialize entities. | API contract decoupled from entities; password field cannot be returned. | M | 2 |
| ATT-01 | Attendance | Race (`AttendanceService.java:145`), no unique key, hardcoded 486 h and 09:00 cutoff, no absences, server-local timezone. | DB uniqueness + idempotent clock endpoints; `ZoneId` config; `required_hours` on internship; absence/leave model; late policy configurable; hours ledger. | Double clock returns the same record; summary reconciles with ledger; absence days counted correctly. | L | 4 |
| COORD-01 | Coordinator queries | Blank names (`AttendanceService.java:74`), zero hours (`CoordinatorStudentController.java:65`), `parseInt(yearLevel)` (`:47`). | Join-based projections for student/company/attendance lists; typed year level; computed hours; pagination. | No blank names; hours match ledger; no 500 on non-numeric year. | M | 4 |
| COORD-02 | Dashboard | Hardcoded activity (`CoordinatorService.java:33-40`), seeded stats (`DataInitializer.java:43-45`). | Derive metrics and activity from audit/domain tables; remove seeded counters. | Dashboard changes when data changes; no constants. | M | 4 |
| NOTIF-01 | Notifications | Arbitrary `userId` access, unpaginated (`NotificationController.java:19-51`). | Principal-scoped `/notifications/me`, pagination, read ownership, unread count, typed payloads. | Cannot read another user's notifications; page size enforced. | M | 2 |
| DB-04 | Boot schema | `ddl-auto=update` + non-idempotent SQL (`application.properties:9,15`; `verification_tables.sql:62-69`). | Flyway `V1__baseline.sql`; `ddl-auto=validate`; remove `spring.sql.init`; seed reference data in migration or idempotent seeder. | Fresh DB migrates cleanly; restart is a no-op; schema drift fails startup. | M | 1 |
| API-02 | Docs | No OpenAPI. | springdoc-openapi with auth scheme, examples, error schema. | `/swagger-ui` and `/v3/api-docs` available in dev only. | S | 1 |
| OBS-01 | Observability | `System.out.println` (`CompanyController.java:29`); no audit. | SLF4J structured logs, request IDs, Actuator health/metrics, audit table for review/decision actions. | Every review/decision produces an audit row; logs are JSON in prod. | M | 5 |
| FE-01 | Routing | `/Page/...`, `/component-N`, dead trees (`RouteFile.jsx`, `MainContent.jsx`, `App.jsx`). | React Router data router; `/login`, `/register`, `/student/*`, `/company/*`, `/coordinator/*`; lazy routes; 404; guards. | No `/component-*` or `/Page/*`; deep link to wrong role → 403 page; unknown path → 404. | M | 1 |
| FE-02 | Server state | Hand-rolled fetch/booleans in every page. | TanStack Query with typed keys, retries, invalidation; shared `http` client with auth/refresh interceptor. | No duplicated fetch logic; cache invalidation on mutations; one error boundary. | L | 1–3 |
| UX-01 | Design system | Inline styles, 900-line pages. | Tailwind + small primitives (`Button`, `Input`, `Card`, `Table`, `Modal`, `Badge`, `EmptyState`, `ErrorState`, `Skeleton`); tokens for CIT-U palette. | No inline style objects except dynamic values; components < 250 LOC; consistent states. | L | 1–5 |
| UI-01 | Monoliths | Top 10 files are 440–918 LOC. | Split by feature: page container + query hook + presentational sections. | ESLint max-lines rule enforced; each file has one reason to change. | M | 3–5 |

### P2 — feature completion

| ID | Area | Problem & evidence | Required change | Acceptance criteria | Effort | Phase |
|---|---|---|---|---|---|---|
| MSG-01 | Messaging | All portals mocked (`MessageData.js:1`, `MessagesPage.jsx:120`, `Messaging.jsx:4`). | `conversations`, `messages`, participants, read receipts; REST + polling or STOMP; authorization by participant; pagination. | Two users exchange messages persisted across reload; non-participant gets 403. | L | 5 |
| ANN-01 | Announcements | Mock (`Announcementpage.jsx:60`). | Entity + CRUD; coordinator authoring; audience (all/company/student); publish date; rich text. | Coordinator publishes; student sees it after refresh; draft invisible. | M | 5 |
| CERT-01 | Certificates | Client canvas, fake list (`Certificates.jsx:6-64`). | Server-generated PDF, certificate registry with verification code, immutable record, download endpoint. | Certificate persists; code verifies; only completed interns eligible. | L | 5 |
| FILE-01 | Previews | No download endpoint; text-only modal. | Presigned URL endpoint + inline PDF/image viewer. | Coordinator opens the actual uploaded file with auth. | M | 2 |
| CO-01 | Company verification UI | No action in coordinator UI; endpoint unused. | Wire `PUT /coordinator/companies/{id}/verification` with reason + audit. | Coordinator approves/rejects from Company Management. | S | 2 |
| INT-01 | Posting lifecycle | No edit UI (`InternshipController.java:57` unused). | Edit screen, draft/published/closed states, validation. | Company edits a posting and students see updates. | M | 3 |
| ATT-02 | Attendance detail | Frontend-only detail (`AttendanceDetail.jsx`). | `GET /attendance/students/{id}?from&to` with day-level records + remarks. | Detail survives reload and matches summary. | M | 4 |
| SEARCH-01 | Search/pagination | Client-side filters everywhere. | Server-side `q`, `status`, `page`, `size`, `sort` for postings, applications, students, companies, notifications. | 10k-row dataset paginates without loading all rows. | M | 3–4 |
| NOTIF-02 | Delivery channels | In-app only for two events. | Email/in-app templates for verification, decision, deadline, announcement; preferences. | Opt-in email delivered on trigger; in-app always. | L | 5 |

### P3 — quality and operations

| ID | Area | Problem & evidence | Required change | Acceptance criteria | Effort | Phase |
|---|---|---|---|---|---|---|
| TEST-01 | Tests | One context-load test (`BackendApplicationTests.java:9`). | Unit (services), slice (`@WebMvcTest`), integration (Testcontainers MySQL), contract, Playwright E2E for 3 portals. | ≥70% service coverage; CI blocks on failure; critical flows E2E. | L | 6 |
| CI-01 | CI/CD | No workflows/Docker. | GitHub Actions: lint, typecheck, test, build, migration check; Dockerfiles + compose (MySQL, backend, frontend). | One-command local stack; PR checks required. | M | 1 |
| DOC-01 | Docs | CRA README. | Setup, architecture, ADRs, API, runbooks, seed accounts. | New developer runs the stack in < 15 min. | S | 6 |
| PERF-01 | Performance | Unpaginated lists, N+1 queries (`CoordinatorCompanyController.java:58`). | Index review, projections, pagination, query counts in tests, bundle splitting. | p95 < 300 ms on seeded 10k dataset; no N+1 on list endpoints. | M | 6 |

---

## 6. Target V2 Architecture

### 6.1 Repository layout

```
citumanagementsystem/
├─ frontend/                 # Vite + React + TypeScript
├─ backend/                  # Spring Boot + Java 17
├─ docs/                     # ADRs, API notes, runbooks
├─ docker-compose.yml        # MySQL 8 + backend + frontend
├─ .env.example
└─ README.md
```

### 6.2 Frontend

```
frontend/
├─ index.html
├─ package.json
├─ tsconfig.json               # strict: true, noUncheckedIndexedAccess, paths @/*
├─ vite.config.ts
├─ tailwind.config.ts
└─ src/
   ├─ main.tsx
   ├─ app/
   │  ├─ App.tsx
   │  ├─ router.tsx            # createBrowserRouter, lazy routes
   │  ├─ providers.tsx         # QueryClient, Auth, Toaster
   │  └─ query-client.ts
   ├─ routes/
   │  ├─ ProtectedRoute.tsx
   │  ├─ RoleRoute.tsx
   │  └─ paths.ts              # single source of route strings
   ├─ features/
   │  ├─ auth/
   │  │  ├─ api.ts
   │  │  ├─ schemas.ts         # zod
   │  │  ├─ hooks/use-login.ts
   │  │  └─ pages/{LoginPage,RegisterPage}.tsx
   │  ├─ student/
   │  │  ├─ api/{profile,opportunities,applications,requirements,attendance}.ts
   │  │  ├─ hooks/
   │  │  └─ pages/{Dashboard,Profile,Opportunities,MyApplications,Requirements,Attendance,Announcements,Messages,Notifications}.tsx
   │  ├─ company/
   │  │  ├─ api/{profile,verification,postings,applicants,slots,certificates}.ts
   │  │  ├─ hooks/
   │  │  └─ pages/...
   │  ├─ coordinator/
   │  │  ├─ api/{verification,students,companies,progress,announcements}.ts
   │  │  ├─ hooks/
   │  │  └─ pages/...
   │  ├─ messaging/            # shared by all portals
   │  ├─ announcements/
   │  └─ notifications/
   ├─ shared/
   │  ├─ ui/                   # Button, Input, Select, Card, Table, Modal, Badge, Tabs, EmptyState, ErrorState, Skeleton, Pagination
   │  ├─ lib/                  # http.ts, query-keys.ts, format.ts, permissions.ts
   │  ├─ hooks/
   │  └─ types/api.ts
   └─ styles/index.css
```

**Rules**

- No feature imports another feature's internals; shared code lives in `shared/`.
- All server access goes through `shared/lib/http.ts` + TanStack Query. No `fetch` in components.
- Forms use `react-hook-form` + `zod`; server errors map to fields.
- Every route is lazy-loaded and role-guarded.
- No `localStorage` identity. Access token in memory; refresh cookie is httpOnly.
- UI primitives are the only place Tailwind class recipes live; pages compose them.
- Mandatory `loading`, `error`, `empty`, and `success` states for every query.

### 6.3 Backend

```
backend/
├─ pom.xml
└─ src/main/
   ├─ java/com/citu/ojt/
   │  ├─ OjtApplication.java
   │  ├─ common/
   │  │  ├─ api/{PageResponse,ApiError}.java
   │  │  ├─ error/{GlobalExceptionHandler,NotFoundException,ConflictException,ForbiddenException}.java
   │  │  ├─ audit/{AuditLog,AuditService}.java
   │  │  └─ config/{OpenApiConfig,JacksonConfig,ClockConfig,WebConfig}.java
   │  ├─ security/
   │  │  ├─ SecurityConfig.java
   │  │  ├─ JwtService.java
   │  │  ├─ JwtAuthenticationFilter.java
   │  │  ├─ AuthPrincipal.java
   │  │  └─ OwnershipGuard.java
   │  ├─ auth/          # AuthController, AuthService, RefreshTokenService, dto/
   │  ├─ user/          # User, UserRepository, UserService
   │  ├─ student/       # StudentProfile, repository, service, api/
   │  ├─ company/       # CompanyProfile, repository, service, api/
   │  ├─ coordinator/   # CoordinatorProfile, repository, service, api/
   │  ├─ verification/  # DocumentType, Document, DocumentReview, service, api/
   │  ├─ internship/    # Internship, repository, service, api/
   │  ├─ application/   # Application, state machine, service, api/
   │  ├─ attendance/    # AttendanceSession, ledger, service, api/
   │  ├─ messaging/     # Conversation, Message, service, api/
   │  ├─ announcement/  # Announcement, service, api/
   │  ├─ notification/  # Notification, service, api/, listeners/
   │  ├─ certificate/   # Certificate, renderer, service, api/
   │  ├─ file/          # StorageService, S3StorageService, LocalStorageService
   │  └─ bootstrap/     # ReferenceDataSeeder
   └─ resources/
      ├─ application.yml
      ├─ application-dev.yml
      ├─ application-prod.yml
      └─ db/migration/
         ├─ V1__baseline.sql
         ├─ V2__indexes.sql
         └─ V3__seed_reference_data.sql
```

**Rules**

- Controller: HTTP mapping, validation, principal injection only. ≤ 120 LOC.
- Service: business rules, transactions, authorization checks. No `JdbcTemplate`.
- Repository: persistence only. No business logic.
- DTO records in/out; entities never cross the HTTP boundary.
- Every mutating service method is `@Transactional`.
- Every list endpoint is paginated and sorted server-side.
- Errors are RFC 9457 `ProblemDetail` with a stable `code`.
- Auditing for verification, decisions and certificate issuance.

### 6.4 Authentication & authorization flow

```
POST /api/v1/auth/login
  → verify BCrypt password + account status
  → access JWT (15 min, in JSON, held in memory)
  → refresh token (7 days, httpOnly Secure SameSite=Lax cookie, hashed in DB)
  → 200 { accessToken, expiresIn, user }

GET /api/v1/auth/me        Authorization: Bearer <jwt>
POST /api/v1/auth/refresh  refresh cookie → rotate token, new access JWT
POST /api/v1/auth/logout   revoke refresh family, clear cookie
```

- `JwtAuthenticationFilter` validates signature, expiry and account status, then populates `SecurityContext`.
- `@EnableMethodSecurity`; controllers use `@PreAuthorize("hasRole('COORDINATOR')")`.
- Ownership is enforced in services: `studentId == principal.studentId`, `companyId == principal.companyId`, or coordinator scope.
- Public endpoints: `/auth/login`, `/auth/register/*`, `/auth/refresh`, `/actuator/health`.
- CORS: explicit origin allowlist from env; credentials only on `/auth/refresh`.
- Rate limiting on login/refresh; BCrypt cost 12; password policy; optional TOTP later.

### 6.5 Data model (target)

```
users(id, email UNIQUE, password_hash, role, status, created_at, updated_at)
student_profiles(user_id PK/FK, student_number UNIQUE, first_name, last_name, program, year_level INT, department, phone)
company_profiles(user_id PK/FK, company_name, industry, company_size, website, phone, address, about, verification_status, verified_at)
coordinators(user_id PK/FK, employee_number UNIQUE, department, program, office_hours, campus)

internships(id, company_id FK, position_title, department, description, required_skills JSON,
            total_slots, accepted_count, required_hours, work_setup, start_date, deadline,
            status ENUM, created_at, version)
applications(id, student_id FK, internship_id FK, status ENUM, cover_letter, notes,
             applied_at, decided_at, decided_by, version,
             UNIQUE(student_id, internship_id))
attendance_sessions(id, application_id FK, work_date, time_in, time_out, status ENUM,
                    minutes_worked, source, remarks,
                    UNIQUE(application_id, work_date))

document_types(id, owner_type, name, required)
documents(id, owner_type, owner_id, document_type_id, storage_key, original_name,
          mime_type, size_bytes, checksum, status ENUM, reviewed_by, reviewed_at, remarks,
          version, UNIQUE(owner_type, owner_id, document_type_id))

conversations(id, created_at)
conversation_participants(conversation_id, user_id, last_read_at, PRIMARY KEY(conversation_id,user_id))
messages(id, conversation_id, sender_id, body, sent_at, read_at)

announcements(id, author_id, title, body, audience ENUM, published_at, expires_at)
notifications(id, user_id, type, title, body, entity_type, entity_id, read_at, created_at)
certificates(id, application_id UNIQUE, serial UNIQUE, issued_by, issued_at, pdf_key, verification_code)
refresh_tokens(id, user_id, token_hash, family_id, expires_at, revoked_at)
audit_logs(id, actor_id, action, entity_type, entity_id, before_json, after_json, created_at)
```

- Charset `utf8mb4`, timezone UTC in DB, `Asia/Manila` at the application boundary.
- `ddl-auto=validate`; Flyway owns schema changes.
- Reference data (document types, programs) seeded idempotently.

### 6.6 Storage

```
StorageService
  StoredObject put(InputStream, String filename, String contentType, long size)
  URI presignedGet(String key, Duration ttl)
  void delete(String key)
```

- `LocalStorageService` for dev (gitignored directory, served through an authenticated controller).
- `S3StorageService` for prod: private bucket, SSE-S3/KMS, lifecycle rules, presigned URLs ≤ 5 min.
- Upload validation: allowlist (PDF, PNG, JPEG), ≤ 10 MB, magic-byte check, checksum, optional ClamAV hook.
- No file contents in MySQL; no binaries in Git.

### 6.7 OJT business rules to formalize

| Rule | Recommendation |
|---|---|
| Slot reservation | Reserve on **acceptance**, not application. Capacity check inside a transaction with row lock. |
| Application lifecycle | `SUBMITTED → SHORTLISTED → ACCEPTED / REJECTED / WITHDRAWN`; rejection is a status, never a delete. |
| Required hours | Per internship (`required_hours`), default from program; exposed on application. |
| Attendance | One row per application per work date; idempotent clock-in/out; absence generated by policy; coordinator override with reason. |
| Late policy | Configurable per company/internship; default 09:00 Asia/Manila. |
| Verification | One document model; per-document status; owner aggregate recomputed transactionally. |
| Certificates | Issued only when hours ≥ required and application `ACCEPTED`; serial + verification code; immutable. |
| Coordinator accounts | Invite-only; no public registration; password reset forced on first login. |

---

## 7. Phased Delivery Plan

> Phases are sequential because security and schema decisions gate everything else. UI work can run in parallel once Phase 1 contracts are fixed.

### Phase 0 — Audit & V2 setup (complete)
- Read-only audit of `Final`.
- `v2` orphan branch with this roadmap.
- **Exit:** roadmap approved by owner.

### Phase 1 — Foundation & security (≈ 2 weeks)
- Monorepo scaffold: Vite + TS + Tailwind + Router + Query; Spring Boot skeleton.
- Flyway `V1__baseline`; `ddl-auto=validate`; Docker Compose MySQL.
- JWT access/refresh, `SecurityConfig`, `@PreAuthorize`, `CurrentUser`, ownership guard.
- Global error handler, Bean Validation, OpenAPI, `.env.example`, CI.
- Design tokens + core UI primitives; route map; login/refresh/logout.
- **Exit:** no endpoint is public except auth; login works end-to-end; fresh DB migrates; CI green; no secrets in Git.

### Phase 2 — Identity & verification (≈ 2 weeks)
- Canonical user/profile schema; three roles; coordinator invite flow.
- Unified document pipeline; storage adapter; upload validation.
- Verification queue with real reviewer, transaction, audit, file preview/download.
- **Exit:** student upload appears in coordinator queue; approve/reject is atomic and audited; files private.

### Phase 3 — Internships & applications (≈ 2 weeks)
- Posting CRUD + lifecycle; server-side search/pagination.
- Capacity model with locking; duplicate-application constraint.
- Application state machine; shortlist/accept/reject; notifications.
- **Exit:** concurrency test proves no oversell; no cross-company data leak; invalid transitions rejected.

### Phase 4 — Attendance & progress (≈ 1.5 weeks)
- Idempotent clock-in/out; timezone; unique constraint; absence/leave model.
- Hours ledger + required hours; coordinator monitoring with joins and pagination.
- CSV/PDF export from server data.
- **Exit:** double clock is idempotent; hours reconcile; coordinator sees real names/hours.

### Phase 5 — Engagement features (≈ 2 weeks)
- Messaging backend + three-portal UI; participant authorization.
- Announcements CRUD + audience.
- Certificates: server PDF, registry, verification.
- Notification triggers + email channel.
- **Exit:** each feature works across reload and respects authorization.

### Phase 6 — Hardening & release (≈ 1 week)
- Test pyramid, E2E for three portals, a11y audit, performance pass.
- Docs, runbooks, seed accounts, deployment.
- **Exit:** staging sign-off; coverage and performance targets met.

**Total:** ≈ 10–11 weeks for one full-stack engineer; 6–7 weeks with a second engineer working frontend/backend in parallel from Phase 2.

---

## 8. Quality Gates / Definition of Done

- TypeScript `strict`, no `any` in domain code, ESLint + Prettier clean.
- Java: Spotless/Checkstyle, no raw JDBC in controllers/services, no entity in API signatures.
- Every endpoint: authenticated (unless explicitly public), authorized, validated, documented, paginated if a list.
- Every mutation: transactional, audited where relevant, covered by an integration test.
- Every screen: loading, error, empty, success; keyboard navigable; labelled controls.
- No secret, binary or generated file in Git.
- CI: lint → typecheck → unit → integration (Testcontainers) → build → migration check.
- Coverage: ≥ 70% services, 100% of P0 acceptance tests.

---

## 9. Risks, Assumptions & Decisions Needed

### Assumptions

- MySQL 8 remains the database; schema can be rebuilt (no production data contract confirmed).
- Spring Boot 4.x is retained (V1 already uses 4.1.0); Java 17 is the floor, Java 21 optional.
- Tailwind CSS v4 and TanStack Query v5 are acceptable.
- S3-compatible storage is available in the target environment; local adapter covers dev.
- One coordinator role (no multi-tenant departments) for V2.0.

### Risks

| Risk | Impact | Mitigation |
|---|---|---|
| Schema rebuild loses V1 demo data | Medium | Provide a one-off import script; keep `Final` untouched as reference. |
| Spring Boot 4 + springdoc compatibility | Low | Verify in Phase 1; fall back to Boot 3.5 LTS only if a blocker appears. |
| S3 not available | Medium | Local adapter behind the same port; presigned URLs abstracted. |
| Unclear OJT policy (hours, late, absence) | High | Decisions below before Phase 4; make rules configurable. |
| Scope creep from mock features | High | Phase 5 is explicitly gated; no messaging/announcements before core is secure. |
| Single-engineer bandwidth | Medium | Phase ordering is strict; P2 can slip without blocking launch. |

### Decisions needed before Phase 1

1. **Coordinator onboarding:** invite-only (recommended) vs public registration.
2. **Slot semantics:** reserve on acceptance (recommended) vs on application.
3. **Required hours:** per internship with program default (recommended) vs global constant.
4. **Attendance approval:** coordinator/supervisor approval (recommended) vs self-service only.
5. **Certificates:** company-issued with coordinator counter-sign (recommended) vs auto-issued on completion.
6. **V1 data:** migrate existing rows vs start clean (recommended: clean, with optional demo seed).
7. **Hosting/storage:** S3 vs Azure Blob vs local; target cloud.
8. **Java version:** 17 (current) vs 21 (recommended if infra allows).

---

## Appendix A — Backend endpoint inventory (57)

| Module | Method & path |
|---|---|
| Auth | `POST /api/auth/register/student`, `POST /api/auth/register/company`, `POST /api/auth/login` |
| Users | `GET /api/users`, `GET /api/users/{userId}`, `PUT /api/users/{userId}`, `DELETE /api/users/{userId}` |
| Students | `GET /api/students/{studentId}`, `PUT /api/students/{studentId}` |
| Company | `GET /api/company/{userId}`, `PUT /api/company/{userId}`, `GET /api/companies/by-user/{userId}` |
| Coordinator | `GET /api/coordinator`, `GET /api/coordinator/activity`, `PUT /api/coordinator`, `GET /api/coordinator/students`, `GET /api/coordinator/companies`, `PUT /api/coordinator/companies/{companyId}/verification` |
| Internships | `POST /api/internships/company/{companyId}`, `GET /api/internships/company/{companyId}`, `GET /api/internships/company/{companyId}/stats`, `GET /api/internships/open`, `GET /api/internships/{id}`, `PUT /api/internships/{id}`, `PATCH /api/internships/{id}/status`, `PATCH /api/internships/{id}/slots`, `DELETE /api/internships/{id}` |
| Applications | `GET /api/applications`, `GET /api/applications/student/{studentId}`, `GET /api/applications/student/{studentId}/active`, `GET /api/applications/student/{studentId}/details`, `GET /api/applications/company/{companyId}`, `POST /api/applications`, `PATCH /api/applications/{id}/status`, `DELETE /api/applications/{id}` |
| Attendance | `GET /api/attendance?from&to`, `GET /api/attendance/summary`, `GET /api/attendance/recent`, `POST /api/attendance/time-in`, `POST /api/attendance/time-out` |
| Requirements | `GET /api/requirements/student/{studentId}`, `GET /api/requirements/summary/student/{studentId}`, `POST /api/requirements/{id}/upload` |
| Verification | `GET /api/verification`, `PUT /api/verification/student-documents/{submissionId}/status`, `PUT /api/verification/company-documents/{submissionId}/status`, `POST /api/verification`, `GET /api/verification/status/{companyId}`, `GET /api/verification/pending`, `PATCH /api/verification/{id}/status` |
| Notifications | `GET /api/notifications/user/{userId}`, `GET /api/notifications/user/{userId}/unread`, `GET /api/notifications/{id}`, `GET /api/notifications/user/{userId}/unread-count`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/user/{userId}/read-all`, `DELETE /api/notifications/{id}` |
| Test | `GET /` (`TestController.java:9`) |

**Missing backend surface:** messages, conversations, announcements, certificates, files/downloads, password reset, refresh tokens, audit logs, admin.

---

## Appendix B — Verification of branch preservation

Commands run after the audit:

```text
git rev-parse origin/master   → b406847ce24b0e761059b6feefe95e95c44760ac
git rev-parse origin/Final    → 0bcda61efb6950ea37b383d4f2da125d528729a1
git rev-parse origin/AdlawanMaster → a77c66897c4f8124d76a7dc4f4b9bff92d67fea9
git rev-parse origin/Incomplete    → f46835fefec27143b4d943230fa4cca324493fd6
git rev-parse origin/LariosaBranch → 8af6a37c09d270c8c7a101f6d92b9bf48071501a
git rev-parse origin/LoquillanoBranch → ec2a783d7da91d5bc89a11a4bac135b5f0e528cf
git rev-parse origin/Villaceran-master → 1e16cb41806e41e951f74bcdf6a57b05a2492b3d
```

`v2` has no parent commit and contains only this document. No remote was updated.
