# Phase 9 — Academic Terms, Placements & Supervisors

Status: **complete**. This phase adds the program-structure layer: terms, student enrollment, placement records, company supervisors, and MOA validity.

## Delivered

| Area | Implementation |
|---|---|
| Academic terms | Create/list terms, activate one term at a time, required-hours default, semester and date validation. |
| OJT enrollment | Coordinator enrolls a student in a term with required hours and status; one enrollment per student per term. |
| Placement lifecycle | Accepted applications create an `ACTIVE` placement automatically; migration backfills existing accepted applications. |
| Company supervisors | Company-managed supervisor records with contact details, email uniqueness per company, create/edit/remove. |
| Supervisor assignment | Company assigns a supervisor, end date, and status (`ACTIVE`, `COMPLETED`, `TERMINATED`) to each placement. |
| MOA validity | Company profile stores MOA reference and validity dates; coordinator updates it; dashboards and placements show validity state. |
| Acceptance guard | Accepting an application is blocked when the company's configured MOA is expired or not yet active. |
| Dashboards | Student term/placement/supervisor/MOA card; company MOA/supervisor/placement stats; coordinator active-term/enrollment/supervisor stats. |
| Audit | Term creation/activation, enrollment upserts, supervisor CRUD, placement updates, and MOA updates. |
| Dev seed | Active `OJT 2026-2027` term, demo enrollment, linked placement, and demo MOA validity. |

## Migration

`V7__phase_9_terms_placements.sql`:

- `academic_terms`
- `ojt_enrollments` (`UNIQUE(student_id, term_id)`)
- `company_supervisors` (`UNIQUE(company_id, email)`)
- `placements` (`UNIQUE(application_id)`)
- `company_profiles.moa_reference`, `moa_valid_from`, `moa_valid_until`
- Backfill of `ACTIVE` placements for existing accepted applications.

## Endpoints

| Method | Path | Auth |
|---|---|---|
| GET / POST | `/api/v1/coordinator/terms` | Coordinator |
| POST | `/api/v1/coordinator/terms/{id}/activate` | Coordinator |
| GET / POST | `/api/v1/coordinator/terms/{termId}/enrollments` | Coordinator |
| PATCH | `/api/v1/coordinator/companies/{id}/moa` | Coordinator |
| GET / POST | `/api/v1/company/supervisors` | Company |
| PUT / DELETE | `/api/v1/company/supervisors/{id}` | Company |
| GET | `/api/v1/company/placements` | Company |
| PATCH | `/api/v1/company/placements/{id}` | Company |

## Frontend routes

- `/coordinator/terms`
- `/company/supervisors`
- `/company/placements`

## Verification evidence

```text
Backend:   110 tests, 0 failures, 3 skipped locally (Testcontainers requires Docker)
Frontend:  14 Vitest tests passed
E2E:       13 Playwright tests passed
Build:     production build succeeded, 255.14 kB entry (78.78 kB gzip)
Flyway:    V7 applied to local MySQL 8.4; schema validation passed
```

Manual API checks against the running stack:

| Check | Result |
|---|---|
| Active term seeded | `OJT 2026-2027`, 486 hours, active |
| Student dashboard | active enrollment, active placement, MOA `VALID` |
| Company dashboard | MOA `VALID` until 2027-11-26, 1 active placement, 0 supervisors initially |
| Company placement | Demo Student, `OJT 2026-2027`, 100% hours, MOA `VALID` |
| Coordinator student detail | enrollment and placement included |
| Coordinator company detail | MOA reference and supervisors included |
| Supervisor create | 201, normalized email |
| Placement supervisor assignment | returned assigned supervisor |
| Placement supervisor clear | returned no supervisor, status restored to `ACTIVE` |
| Enrollment upsert | 200/201, active, 486 hours |
| MOA update | reference and dates updated |
| Supervisor delete | 204 |
| Audit | `SUPERVISOR_*`, `COMPANY_MOA_UPDATE`, `ENROLLMENT_UPSERT`, `PLACEMENT_UPDATE` |

## Behavior details

- If an active term exists, accepting an application creates or reuses that term's enrollment and links the new placement.
- If no active term exists, the placement is created without an enrollment; a coordinator can enroll the student later.
- MOA checks only block acceptance when dates are configured and invalid. Missing MOA dates remain a visible warning, not an acceptance block, to preserve legacy companies.
- A completed placement sets the end date to today when none is supplied.
- Supervisor deletion leaves placements intact; the supervisor FK is set to null.

## Known limitations

- Supervisors are contact records; they do not have login accounts or an approval portal yet. Supervisor sign-in, timesheet approval, and evaluations remain for Phase 10+.
- Terms can be created and activated but not edited or deleted.
- Enrollment is coordinator-managed; there is no bulk enrollment or student self-enrollment.
- Postings are not directly linked to a term; the placement enrollment carries the term.
- MOA expiry is checked at acceptance, not continuously against active placements.
- Placement detail lists in the coordinator console are surfaced through student/company records; there is no dedicated coordinator placement table yet.
- Supervisor approval of attendance remains Phase 10.

## Next phase

Phase 10 is attendance, leave, and timesheets: holiday calendar, leave requests, supervisor timesheet approval, corrections, DTR PDF, and weekly journals.
