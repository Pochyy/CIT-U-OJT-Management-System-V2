# Phase 10 — Attendance, Leave, Timesheets & Journals

Status: **complete**. This phase adds the day-to-day supervision layer around placements.

## Delivered

| Area | Implementation |
|---|---|
| Holiday calendar | Coordinator manages term holidays; holidays are excluded from expected days and absences. |
| Leave requests | Students submit leave; company or coordinator approves/rejects with notes; approved leave is excluded from absences. |
| Timesheets | Students submit completed weeks; company approves/rejects; approved weeks are locked. |
| Attendance corrections | Company can correct time in/out, status, and remarks until the week is approved. |
| DTR PDF | Server-generated Daily Time Record with holiday/leave rows, totals, and signature lines for student, company, and coordinator. |
| Weekly journals | Students submit weekly reflections; company reviews and comments. |
| Absence rules | Weekdays only, holiday-aware, leave-aware; today is not marked absent before the day ends. |
| Notifications | Leave, timesheet, and journal submissions/reviews notify the other party. |
| Audit | Holiday, leave, timesheet, attendance-correction, and journal actions. |
| Migration | Flyway `V8` for holidays, leave, timesheets, journals, and the company attendance source. |

## Endpoints

| Method | Path | Auth |
|---|---|---|
| GET/POST/DELETE | `/api/v1/coordinator/terms/{termId}/holidays` | Coordinator |
| GET/POST | `/api/v1/student/leave-requests` | Student |
| POST | `/api/v1/student/leave-requests/{id}/cancel` | Student |
| GET | `/api/v1/company/leave-requests` | Company |
| POST | `/api/v1/company/leave-requests/{id}/review` | Company |
| GET | `/api/v1/coordinator/leave-requests` | Coordinator |
| POST | `/api/v1/coordinator/leave-requests/{id}/review` | Coordinator |
| GET/POST | `/api/v1/student/timesheets` | Student |
| GET | `/api/v1/company/timesheets` | Company |
| GET | `/api/v1/company/timesheets/{id}` | Company |
| POST | `/api/v1/company/timesheets/{id}/review` | Company |
| PATCH | `/api/v1/company/attendance/{sessionId}` | Company |
| GET/POST | `/api/v1/student/journals` | Student |
| GET | `/api/v1/company/journals` | Company |
| POST | `/api/v1/company/journals/{id}/review` | Company |
| GET | `/api/v1/student/attendance/dtr` | Student |
| GET | `/api/v1/company/placements/{applicationId}/dtr` | Company |
| GET | `/api/v1/coordinator/students/{studentId}/dtr` | Coordinator |

## Frontend routes

- `/coordinator/terms` now includes holiday management.
- `/student/attendance` now includes leave, timesheet, journal, and DTR controls.
- `/company/leave-requests`
- `/company/timesheets`
- `/company/journals`

## Verification evidence

```text
Backend:   116 tests, 0 failures, 3 skipped locally (Testcontainers requires Docker)
Frontend:  14 Vitest tests passed
E2E:       15 Playwright tests passed
Build:     production build succeeded, 256.24 kB entry (79.02 kB gzip)
Flyway:    V8 applied to local MySQL 8.4; schema validation passed
```

Manual API checks against the running stack:

| Check | Result |
|---|---|
| Holiday creation/deletion | 201 / 204 |
| Holiday excluded from expected days | expected 4 → 3 |
| Leave request create/review | 201 → APPROVED |
| Approved leave today | `leaveDays=1`, `todayStatus=LEAVE`, rate recalculated 33.3% |
| DTR student / company / coordinator | 15,465 bytes each, `%PDF-` header |
| Timesheet submit | 201 `SUBMITTED`, total minutes computed from sessions |
| Timesheet approve | 200 `APPROVED` |
| Journal submit/review | 201 `SUBMITTED` → `REVIEWED` |
| Attendance correction after approval | blocked with `TIMESHEET_APPROVED` |
| Existing shortlist/placement flows | regression suite green |

## Behavior details

- Expected days exclude weekends, holidays, and approved leave; leave days are reported separately.
- Today is `NOT_STARTED` until a session exists, rather than being counted absent at the start of the day.
- Timesheets can only be submitted for a completed week (week end on or before today).
- Approved timesheets lock attendance corrections for that week.
- DTR ranges are capped at 370 days and include holiday/leave labels.
- Journals can be resubmitted until the company marks them reviewed.
- Company users act as the approval authority; the assigned supervisor is printed on the DTR.

## Known limitations

- Company supervisors still do **not** have login accounts or a supervisor portal. Company users approve on behalf of the assigned supervisor.
- Coordinator leave/timesheet review endpoints exist, but the coordinator UI currently focuses on holidays, progress, and student records.
- No leave balances, half-day policy, holiday bulk import, or recurring holidays.
- No journal attachments or timesheet attachments.
- Timesheet approval does not require a journal or minimum hours.
- No geolocation/selfie attendance or biometric verification.
- DTR is generated server-side but not digitally signed.
- Supervisor approval audit records the company user, not the supervisor record.

## Next phase

Phase 11 closes the loop: evaluation templates, self/supervisor/coordinator evaluations, completion checklist, certificate revocation/reissue, QR verification, and bulk issuance.
