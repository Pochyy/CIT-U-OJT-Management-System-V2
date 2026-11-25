# Phase 4 — Attendance, Absences & Progress Monitoring

Status: **complete**. This note records the delivered flows, verification evidence, and remaining work.

## Delivered

| Area | Implementation |
|---|---|
| Session model | Existing `attendance_sessions` table mapped with application, date, time in/out, status, minutes, source, remarks |
| Clock in | Idempotent; late cutoff configurable; application row locked to serialize concurrent actions |
| Clock out | Idempotent; computes minutes; rejects time-out before time-in |
| Timezone | `Asia/Manila` by default; configurable via `APP_ATTENDANCE_ZONE` |
| Absence model | Derived from weekdays between placement start and today; no missing-day rows required |
| Student summary | Expected/present/late/absent days, attendance rate, completed and required hours, progress percent |
| Recent history | Last 14 sessions with times, minutes, status |
| Coordinator range | Mon-Fri day grid for accepted placements, statuses, totals, hours, progress |
| CSV export | Server-generated attendance summary download |
| UI | Student attendance page with clock actions/progress/history; coordinator progress page with day grid, detail modal, export |

## API added

| Method | Path | Role |
|---|---|---|
| `GET` | `/api/v1/student/attendance` | Student |
| `POST` | `/api/v1/student/attendance/time-in` | Student |
| `POST` | `/api/v1/student/attendance/time-out` | Student |
| `GET` | `/api/v1/coordinator/attendance?from=&to=` | Coordinator |
| `GET` | `/api/v1/coordinator/attendance/export?from=&to=` | Coordinator |

## Configuration

```yaml
app:
  attendance:
    zone: Asia/Manila
    late-cutoff: "09:00"
```

Environment equivalents: `APP_ATTENDANCE_ZONE`, `APP_ATTENDANCE_LATE_CUTOFF`.

## Concurrency and correctness

- Clock actions lock the application row with `PESSIMISTIC_WRITE`.
- `UNIQUE(application_id, work_date)` remains the final guard against duplicate daily rows.
- Repeating clock-in or clock-out returns the existing record instead of creating a duplicate.
- Time-out before time-in is rejected.
- Required hours come from `internships.required_hours`; the fallback is 486 only when unset.
- Absences are derived, so a missing record is not silently treated as a present day.
- Coordinator ranges are capped at 31 days.

## Verification evidence

```text
Frontend: lint 0, typecheck 0, 13 tests passed, production build succeeded
Backend:  ./mvnw clean verify -> 47 tests, 0 failures
Schema:   existing attendance table validated by Hibernate; no new migration required
```

### Runtime (MySQL 8.4.9, Asia/Manila)

| Flow | Result |
|---|---|
| Update accepted placement start date | 200; start 2026-11-23 |
| Student attendance summary | 3 expected weekdays, 3 absent before clock-in |
| Clock in | 200 `LATE` at 08:53 PM (after 09:00 cutoff) |
| Repeated clock in | 200, same record, no duplicate |
| Clock out | 200, `minutesWorked = 0` (immediate clock-out) |
| Repeated clock out | 200, same record |
| Summary after actions | 1 late, 2 absent, 33.3% attendance, 0 updated hours |
| Coordinator range | Mon/Tue `ABSENT`, Wed `LATE` with time |
| CSV export | 200 `text/csv` with summary row |
| Browser student attendance | placement, times, stats, recent row rendered |
| Browser coordinator progress | weekly grid with absences/late and detail action rendered |

## Issues found and fixed

1. **Java 17 does not support `List.reversed()`.** Replaced with an index-based reverse loop.
2. **No V5 migration was needed.** The attendance table already existed with the required unique constraint and status check; the new entity maps it directly and Hibernate validation passes.
3. **Clock-in during an immediate runtime smoke test produced 0 minutes.** That is correct for an immediate clock-out and is reflected in the hours ledger.

## Deferred

- Coordinator manual attendance correction and leave approval.
- Overtime/undertime rules and half-day policy.
- Holiday calendars.
- Attendance pagination for large cohorts.
- Testcontainers concurrency test (current coverage: unit tests + runtime API).

## Local run

```bash
cp .env.example .env
docker compose up -d mysql
cd backend && ./mvnw spring-boot:run
cd frontend && npm ci && npm run dev
```

App: `http://localhost:5174` — API: `http://localhost:8080` — Swagger: `http://localhost:8080/swagger-ui.html`.
