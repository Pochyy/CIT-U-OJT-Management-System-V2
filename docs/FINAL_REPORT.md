# CIT-U OJT Management System V2 - Final Report

Status: **Phase 0-11 complete; Phase 12 not started; repository migration complete**

Baseline implementation commit: `13f686f` (`feat(phase-11): add evaluations, completion sign-off, and certificate lifecycle`)

Report date: 2026-11-27

Repository: canonical copy at `https://github.com/Pochyy/CIT-U-OJT-Management-System-V2` on branch `main`. The original `v2` branch at `https://github.com/Pochyy/citumanagementsystem` was deleted after verification and owner approval.

---

## 1. Executive summary

V2 rebuilds the CIT-U OJT management system as a secure, database-backed application with three working portals (student, company, coordinator) plus public certificate verification. The work replaced a V1 codebase whose APIs were effectively public, whose object-level authorization was absent, whose data model was duplicated, and whose messaging, announcements, coordinator notifications, and certificates were mocked.

Phases 0-11 delivered the complete core OJT lifecycle:

- account creation, verification, profiles, sessions, and recovery;
- internship postings and applications with capacity locking;
- placements, academic terms, supervisors, and MOA validity;
- attendance, absences, holidays, leave, timesheets, journals, and DTR PDFs;
- messaging, announcements, notifications, and audit logging;
- evaluation templates and student/supervisor/coordinator evaluations;
- completion checklists and coordinator sign-off;
- server-generated certificates with serials, verification codes, QR codes, revocation, reissue, and bulk issuance;
- CI, automated tests, Docker support, and operational documentation.

The result is **complete for the Phase 0-11 core workflow**, but **not a fully production-hardened replacement** for every V1 or future capability. Phase 12 (supervisor accounts and a supervisor portal) was selected but has not been implemented. Reporting, official grade transmutation, configurable certificate administration, real-time messaging, V1 data migration, and production observability remain future work.

---

## 2. V1 baseline

The original audit is in `V2_ROADMAP.md`. Its headline findings:

| V1 status | Capabilities | Share |
|---|---:|---:|
| Wired end-to-end | 16 of 66 | 24% |
| Partial / fragile | 23 | 35% |
| Mock / UI-only | 7 | 11% |
| Missing | 20 | 30% |

The highest-risk V1 problems were:

1. **No real authentication or authorization.** APIs were public; identity and role were client-controlled.
2. **Object-level authorization was absent.** IDs in URLs allowed access to other students, companies, applications, attendance records, notifications, and documents.
3. **Duplicated data model.** Parallel `users`/`user_accounts`, `students`/`student_profiles`, and `companies`/`company_profiles` tables were written with raw JDBC outside a transaction.
4. **Mock headline features.** Messaging, announcements, coordinator notifications, and certificates persisted nothing.
5. **Disconnected document pipelines.** Student uploads never reached the coordinator verification queue.
6. **Unsafe file handling.** Local disk with unsanitized names, `LONGBLOB` storage, leaked server paths, and no authenticated download endpoint.
7. **Capacity and history defects.** Slot oversell, duplicate applications, and hard-deleting rejected applications.
8. **Untrustworthy coordinator views.** Seeded statistics, hardcoded activity, blank names, and zeroed hours.
9. **Schema drift.** `ddl-auto=update` plus ad-hoc SQL mutated the database on every boot.
10. **Secrets and default credentials in the repository.**

The audit also identified salvageable design intent: the domain concepts, the maroon/gold CIT-U visual direction, and the core posting -> apply -> review / attendance flows.

---

## 3. V2 architecture

| Layer | Implementation |
|---|---|
| Frontend | Vite, React 19, TypeScript strict, Tailwind CSS v4, TanStack Query v5, React Router v7 |
| Backend | Spring Boot 4.1.3, Java 17, Spring Security (JWT), Spring Data JPA, Bean Validation, Flyway, MySQL 8 |
| API docs | springdoc-openapi in the `dev` profile |
| Database | MySQL 8.4, Flyway V1-V9, `ddl-auto=validate` |
| Storage | `StorageService` abstraction; local filesystem for dev, S3-compatible target for production |
| PDF | OpenPDF 2.0.3 for certificates and DTRs |
| QR | ZXing 3.5.3 |
| Tests | JUnit 5, Mockito, Testcontainers, Vitest, Playwright |
| CI | GitHub Actions: frontend, backend, and MySQL-backed E2E jobs |

Architecture rules preserved throughout:

- Flyway owns the schema; migrations are immutable after release.
- UTC in the database, `Asia/Manila` at the attendance boundary.
- JWT access tokens plus rotating refresh cookies; no client-controlled roles.
- `@PreAuthorize` at controllers and ownership/service checks for object access.
- RFC-style error codes through `ApiException` and `ProblemDetail` handling.
- Audit records for verification, decisions, attendance, certificates, evaluations, completion, and administrative actions.
- No binaries in MySQL or Git; uploads go through the storage abstraction.

---

## 4. Phase-by-phase delivery

| Phase | Delivered scope | Commit |
|---|---|---|
| 0 | V1 audit, V2 roadmap, orphan `v2` branch | `2f963a2` |
| 1 | Secure foundation, JWT/RBAC, Flyway baseline, UI shell, CI | `6f42cf0` |
| 2 | Registration, invites, unified documents, storage, verification queue | `d6a61b1` |
| 3 | Internships, applications, capacity locking, decision flow | `66d8c02` |
| 4 | Attendance, absences, hours ledger, progress, CSV | `0460266` |
| 5 | Messaging, announcements, certificates, email | `02e7a87` |
| 6 | Hardening, lazy routes, Testcontainers, Playwright, Docker | `b991341` |
| 7 | Password reset/change, email verification, profiles, sessions | `3280acb` |
| 8 | Coordinator directories, live dashboards, audit viewer, public verification | `ac337df` |
| 9 | Academic terms, enrollment, placements, supervisors, MOA | `d89d75c`, fix `839ee54` |
| 10 | Holidays, leave, timesheets, corrections, DTR PDFs, journals | `2aea901`, fixes `433e61f`, `9ebbec7`, `5a9cefa`, `7d5cc43` |
| 11 | Evaluations, completion checklist, certificate lifecycle, QR, bulk issuance | `13f686f` |

Phase notes live in `docs/PHASE_1_NOTES.md` through `docs/PHASE_11_NOTES.md`.

---

## 5. Before and after by capability area

| Capability | V1 baseline | V2 result |
|---|---|---|
| Authentication | Public APIs; client-side identity | JWT access tokens, rotating refresh cookies, reuse detection, BCrypt, rate limiting |
| Authorization | No object-level checks; IDOR everywhere | Role checks plus ownership/placement/company/application guards |
| Identity model | Duplicate user/student/company tables, raw JDBC | Canonical `users` plus student, company, and coordinator profiles; transactional updates |
| Documents | Two disconnected pipelines; `LONGBLOB` | One document model, typed requirements, storage abstraction, coordinator review queue, authenticated downloads |
| Internships & applications | Slot oversell, duplicate applications, rejection deleted rows | Transactional capacity checks, duplicate guard, status machine, history preserved |
| Attendance | Check-then-act race, hardcoded 486 hours, no absences | Idempotent clock-in/out, timezone handling, hours ledger, absence policy, CSV export |
| Terms & placements | Missing | Academic terms, OJT enrollment, placements, supervisors, MOA validity gates |
| Leave & holidays | Missing | Term holiday calendar, leave requests/reviews, holiday/leave-aware absences |
| Timesheets & journals | Missing | Weekly timesheets, corrections, approval locking, weekly journals with review |
| DTR | Missing | Server-generated PDF with holiday/leave rows, totals, and signature lines |
| Messaging | In-memory mocks | Persisted conversations, participants, messages, unread state |
| Announcements | Mock / local state | Persisted coordinator announcements with audiences |
| Notifications | Partial and mock coordinator items | Persisted in-app notifications plus transactional email integration |
| Coordinator console | Seeded stats, hardcoded activity | Live dashboards, student/company directories, verification queue, audit viewer |
| Certificates | Browser canvas and fake issued list | Server PDF, serial + verification code, registry, public verification, QR, revocation, reissue, bulk issuance |
| Evaluations | Missing | Role-specific templates, weighted criteria, student/supervisor/coordinator submissions |
| Completion | Missing | Document, hours, and evaluation checklist; exit interview and clearance; coordinator sign-off |
| Security hardening | No tests or CI enforcement | 134 backend tests, 14 frontend tests, 17 E2E tests, CI, Docker, runbook |
| Audit | Absent | Persistent audit log with actor, action, entity, before/after, timestamp |

---

## 6. Current capabilities by role

### Student

- Register, verify email, recover password, manage profile and sessions.
- Upload required documents and track verification.
- Browse postings, apply, withdraw, and track decisions.
- View placement, attendance, leave, timesheets, journals, and DTR.
- Submit self-evaluation and view certificates.
- Message companies/coordinator, receive announcements and notifications.

### Company

- Manage company profile, verification, postings, applicants, and placements.
- Review student documents, attendance, leave, timesheets, and journals.
- Submit supervisor evaluations for accepted interns.
- Issue completion certificates when eligibility is met.
- Message students/coordinator, receive announcements and notifications.

### Coordinator

- Verify student and company documents.
- Manage students, companies, academic terms, holidays, enrollments, placements, supervisors, and MOAs.
- Monitor live progress, attendance, evaluations, and completion.
- Author evaluation templates and submit coordinator evaluations.
- Sign off completion checklists.
- Issue, bulk-issue, revoke, and reissue certificates.
- Review the audit log and manage announcements/messages/notifications.

### Public

- Verify a certificate by verification code.
- See valid or revoked status, student, company, position, hours, issue date, serial, and revocation reason.
- Scan the QR code printed on a certificate to open the verification page.

---

## 7. Security and data-integrity controls

- JWT access/refresh token rotation with family reuse detection.
- Password policy, BCrypt hashing, login rate limiting, password reset and change flows.
- Email verification and session revocation.
- Role-based controller guards and service-level ownership checks.
- Coordinator-only certificate lifecycle, evaluation templates, completion sign-off, and audit viewer.
- Company-only access to owned applications, documents, placements, and evaluations.
- Student-only access to their own placement and documents.
- Flyway schema ownership with `ddl-auto=validate`.
- Transactional writes for verification, decisions, capacity, attendance, completion, and certificates.
- Pessimistic locking for capacity-sensitive application decisions.
- Unique constraints for duplicate applications, attendance sessions, certificate serials, and verification codes.
- File upload validation through the storage abstraction; no file bytes in MySQL.
- Audit records for security- and lifecycle-sensitive actions.
- Development seed accounts are environment-configurable and disabled in the `prod` profile.

---

## 8. Quality and verification evidence

Final local gates for Phase 11:

```text
Backend:   134 tests, 0 failures, 3 skipped locally
           (Testcontainers requires Docker; the integration test runs in CI)
Frontend:  14 Vitest tests passed
E2E:       17 Playwright tests passed
Build:     production build succeeded, 257.71 kB entry (79.35 kB gzip)
Flyway:    V9 applied to local MySQL 8.4; schema validation passed
CI:        run 45681862761 - success
```

CI run: `https://github.com/Pochyy/citumanagementsystem/actions/runs/45681862761`

Test growth across delivery:

| Phase | Backend tests | Frontend tests | E2E tests |
|---|---:|---:|---:|
| 1 | 9 | 8 | 0 |
| 2 | 25 | 13 | 0 |
| 3 | 40 | 13 | 0 |
| 4 | 47 | 13 | 0 |
| 5 | 61 | 13 | 0 |
| 6 | 64 | 13 | 2 |
| 7 | 91 | 14 | 6 |
| 8 | 99 | 14 | 10 |
| 9 | 110 | 14 | 13 |
| 10 | 116 | 14 | 15 |
| 11 | 134 | 14 | 17 |

Phase 11 manual smoke checks:

| Check | Result |
|---|---|
| Student, supervisor, and coordinator evaluation rubrics | Created and activated |
| Weighted evaluation submissions | 80.0% for each role |
| Completion checklist before sign-off | Documents/hours/evaluations complete; exit/clearance pending |
| Completion sign-off | Signed off by `OJT Coordinator` |
| Certificate revocation | Public verification returned `valid=false` with reason |
| Certificate reissue | New serial with `replacesCertificateId` |
| Automatic replacement link | Later issuance linked to the latest revoked certificate |
| QR-bearing PDF | 2,587 bytes, `%PDF-` header |
| Public verification of replacement | `valid=true` |

---

## 9. Known limitations and deferred work

### Supervisor access

- Company supervisors do not have login accounts or a dedicated portal.
- Company users submit supervisor evaluations and approvals on their behalf.
- Per-supervisor accountability and assignment-scoped access are not yet implemented.
- This was selected as Phase 12 scope but is **not started**.

### Reporting and analytics

- Dashboards are live, but there is no general report builder.
- No cohort summaries, placement completion reports, certificate registers for external audit, or bulk CSV import.
- CSV export exists for attendance/hours, not a full reporting suite.

### Grading and certificate administration

- Evaluations produce a percentage, not an official CIT-U numeric/letter grade.
- No configurable grade transmutation or rubric version pinning beyond the template row.
- Certificate signatories and certificate templates are not configurable.
- No digital PDF signature; QR verification depends on the registry API.
- Certificate lifecycle notifications are in-app only; no lifecycle email.
- Revoked PDFs remain in storage but downloads are blocked.

### Messaging and engagement

- Messaging is persisted but not real-time (no SSE/WebSocket).
- No message attachments.
- Announcement editing/scheduling and email preferences are limited or absent.
- No interview scheduling, e-signatures, or saved postings.

### Data and operations

- No V1 data migration; V2 starts clean.
- No SSO/OIDC, mobile/PWA experience, localization, or Open Badges.
- No CSP/security-header hardening, centralized observability, load testing, dependency/image scanning, or backup/restore drill evidence.
- SMTP and S3 adapters exist behind configuration but are not covered by full integration tests in CI.
- Active-certificate uniqueness is enforced in the service, not by a partial database unique constraint.
- Bulk issuance is synchronous and intended for small cohorts.

---

## 10. Production-readiness checklist

| Area | State |
|---|---|
| Environment-based secrets and CORS | Ready |
| Flyway migrations and schema validation | Ready |
| Health endpoint and Docker Compose | Ready |
| JWT/RBAC/object authorization | Ready |
| Upload validation and storage abstraction | Ready for local; S3 needs staging verification |
| Email | Dev logs links; SMTP needs staging verification |
| Backup/restore | Runbook commands exist; no restore drill evidence |
| Observability | Not implemented |
| TLS/CSP/security headers | Not implemented |
| Load/performance testing | Not implemented |
| Dependency/image scanning | Not implemented in CI |
| V1 data migration | Not implemented; decision required |
| Branch/repo protection | Not configured in the new repository |

Recommended before real production use: complete Phase 12 supervisor access, add observability and security headers, verify SMTP/S3 in staging, run a backup/restore drill, add load tests and dependency scanning, and decide the V1 data-migration policy.

---

## 11. Repository and branch inventory

| Ref | Commit | Status |
|---|---|---|
| `master` (original) | `b406847ce24b0e761059b6feefe95e95c44760ac` | Original team branch; untouched |
| `Final` (original) | `0bcda61efb6950ea37b383d4f2da125d528729a1` | Original team branch; untouched |
| `v2` (original) | `5fda90b6a2d3fac4246960280c14b6d52c366d6d` | Deleted after verification and owner approval |
| `main` (new repository) | `5fda90b6a2d3fac4246960280c14b6d52c366d6d` before the migration-status commit | Canonical standalone copy |

The new repository is:

`https://github.com/Pochyy/CIT-U-OJT-Management-System-V2`

Migration rules:

- Only the V2 work was copied; no `master`, `Final`, or teammate branches were moved.
- The local-only `LOCAL_FUTURE_IDEAS.md` is not committed or copied.
- The original `v2` branch was deleted only after the owner verified the new repository and gave explicit approval.
- A local Git bundle was retained until deletion was verified.

CI triggers were updated to run on both `main` and `v2` during the migration. The original `v2` is now deleted; `main` is the canonical trigger.

---

## 12. Conclusion

V2 is a complete Phase 0-11 implementation of the core CIT-U OJT workflow. It replaces the V1 security, persistence, and mock-feature failures with an authenticated, validated, audited, test-backed system, and it closes the certificate lifecycle with evaluations, completion sign-off, QR verification, revocation, reissue, and bulk issuance.

It should be described as:

> **Complete for the Phase 0-11 core OJT management workflow; production hardening, supervisor access, reporting, official grading, and V1 migration remain future work.**

The next planned phase is Phase 12: supervisor accounts and a supervisor portal, with company users retaining administrative oversight.
