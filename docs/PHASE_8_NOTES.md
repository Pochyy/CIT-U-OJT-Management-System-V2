# Phase 8 — Coordinator Console & Live Dashboards

Status: **complete**. This phase turns the coordinator role from a verification-only screen into an operating console, and replaces all placeholder dashboards with live data.

## Delivered

| Area | Implementation |
|---|---|
| Student directory | Search by number/name/email/program, account-status filter, document-verification filter, pagination. |
| Student record | Profile, placement progress, documents, applications, certificates, suspend/reactivate/inactivate with reason. |
| Company directory | Search by name/industry/email, account-status filter, verification filter, pagination. |
| Company record | Profile, direct verification override, account status, documents, postings, applications, certificates. |
| Account actions | Suspending/inactivating a student or company revokes all refresh-token families immediately. |
| Verification actions | Coordinators can set company verification to `PENDING`, `VERIFIED`, or `REJECTED` with an audited reason. |
| Student dashboard | Hours, attendance, applications, documents, certificates, unread notifications, open postings. |
| Company dashboard | Postings, applicant pipeline, slots, documents, certificates, notifications. |
| Coordinator dashboard | Student/company counts, verification backlog, open postings, placements, certificates, at-risk students, recent activity. |
| Audit viewer | Paginated audit log with action/entity/actor/date filters and before/after JSON. |
| Public verification | `/verify-certificate` page for employers to check a certificate code. |
| Navigation | Coordinator Students, Companies, Audit log, and Notifications links now resolve. |

## Endpoints

| Method | Path | Auth |
|---|---|---|
| GET | `/api/v1/coordinator/students` | Coordinator |
| GET | `/api/v1/coordinator/students/{id}` | Coordinator |
| PATCH | `/api/v1/coordinator/students/{id}/status` | Coordinator |
| GET | `/api/v1/coordinator/companies` | Coordinator |
| GET | `/api/v1/coordinator/companies/{id}` | Coordinator |
| PATCH | `/api/v1/coordinator/companies/{id}/status` | Coordinator |
| PATCH | `/api/v1/coordinator/companies/{id}/verification` | Coordinator |
| GET | `/api/v1/coordinator/audit` | Coordinator |
| GET | `/api/v1/dashboard/student` | Student |
| GET | `/api/v1/dashboard/company` | Company |
| GET | `/api/v1/dashboard/coordinator` | Coordinator |

## Frontend routes

- `/coordinator/students`
- `/coordinator/students/:id`
- `/coordinator/companies`
- `/coordinator/companies/:id`
- `/coordinator/audit`
- `/coordinator/notifications`
- `/verify-certificate` (public)

## Verification evidence

```text
Backend:   99 tests, 0 failures, 3 skipped locally (Testcontainers requires Docker)
Frontend:  14 Vitest tests passed
E2E:       10 Playwright tests passed
Build:     production build succeeded, 254.05 kB entry (78.49 kB gzip)
Runtime:   Flyway V6, no new migration required
```

Manual API checks against the running stack:

| Check | Result |
|---|---|
| Coordinator dashboard | 2 students, 1 company, 0 pending documents, 6 recent audit entries |
| Student directory | 2 results, paginated, searchable |
| Student detail | 1 application, 5 documents, 1 certificate, progress present |
| Company detail | 1 posting, 2 applications, 4 documents, 1 certificate |
| Audit log | 65+ entries, paginated |
| Student dashboard | applications/documents/certificates/open postings populated |
| Company dashboard | postings/applications/verified documents populated |
| Suspend student | 200; login returns 403 |
| Reactivate student | 200; login returns 200 |
| Company verification PENDING → VERIFIED | 200 both directions |
| Public certificate verification | 200 `valid=true` for a known code |
| Unknown certificate code | 404 rendered as “Not verified” in the UI |

## Security behavior

- Directory and dashboard endpoints are coordinator/student/company scoped with `@PreAuthorize`.
- Account suspension revokes every refresh-token family for that user.
- Status and verification changes record actor, before/after values, and the optional reason in `audit_logs`.
- Audit entries are coordinator-only and read-only.
- Public verification exposes only certificate registry data, never files or account information.
- Directory queries are paginated and bounded to 100 rows per page.

## Issues found and fixed

1. **React lint rejected select-state syncing in effects.** Replaced the effects with derived values from the loaded record.
2. **E2E navigation matched dashboard cards.** Scoped the selectors to the `Portal navigation` landmark.
3. **E2E matched the page description instead of the section heading.** Scoped `Postings` to the heading role.
4. **Pending-document counts included missing documents.** Dashboard counts now require an upload before counting a document as pending review.

## Known limitations

- No bulk import, bulk verification, or CSV export for the directories yet.
- The at-risk dashboard uses accepted applications and computes progress in memory; it is not a cached/materialized metric.
- Direct verification override is independent of the latest document review result; the audit trail records both.
- Certificate registry/revocation is not in this phase; public verification is read-only.
- No QR code on the PDF yet.
- Directory detail lists are unpaginated; list endpoints themselves are paginated.
- No academic-term or supervisor model yet; that remains Phase 9.

## Next phase

Phase 9 introduces academic terms, OJT enrollment, placement lifecycle, company supervisors, and MOA validity.
