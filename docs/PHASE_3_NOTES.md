# Phase 3 — Internships, Applications & Capacity

Status: **complete**. This note records the delivered flows, runtime evidence, and remaining work.

## Delivered

| Area | Implementation |
|---|---|
| Posting lifecycle | `DRAFT → OPEN → CLOSED → OPEN`; closed postings cannot be edited |
| Posting management | Create, edit, publish, close, reopen, delete drafts; company ownership enforced |
| Search & pagination | Server-side `q`, page, size for open internships |
| Required skills | Relational `internship_skills` table; deduplicated on save |
| Student apply | Verified students only; open + unexpired postings; one application per student per posting |
| Application state machine | `SUBMITTED → SHORTLISTED → ACCEPTED/REJECTED`; `WITHDRAWN` from submitted/shortlisted |
| Capacity | `total_slots`/`accepted_count`; acceptance is serialized with a pessimistic lock |
| One accepted internship | A student can only be accepted into one internship |
| Withdrawal | Student withdrawal; company notified |
| Notifications | In-app list, unread count, mark one, mark all; triggered by apply/decision/withdraw |
| Audit | Posting create/update/status/delete and application submit/decision/withdraw |
| UI | Student opportunities + apply modal, student applications + withdraw, company postings + form, company applicants + decision modal, shared notifications page |

## API added

| Method | Path | Role |
|---|---|---|
| `GET` | `/api/v1/student/internships?q=&page=&size=` | Student |
| `GET` | `/api/v1/student/internships/{id}` | Student |
| `GET` | `/api/v1/student/applications` | Student |
| `POST` | `/api/v1/student/applications` | Student |
| `POST` | `/api/v1/student/applications/{id}/withdraw` | Student |
| `GET` | `/api/v1/company/internships` | Company |
| `POST` | `/api/v1/company/internships` | Company |
| `PUT` | `/api/v1/company/internships/{id}` | Company |
| `PATCH` | `/api/v1/company/internships/{id}/status` | Company |
| `DELETE` | `/api/v1/company/internships/{id}` | Company |
| `GET` | `/api/v1/company/applications?status=` | Company |
| `POST` | `/api/v1/company/applications/{id}/decision` | Company |
| `GET` | `/api/v1/notifications` | Authenticated |
| `GET` | `/api/v1/notifications/unread-count` | Authenticated |
| `POST` | `/api/v1/notifications/{id}/read` | Authenticated |
| `POST` | `/api/v1/notifications/read-all` | Authenticated |

## Database

`V4__phase_3_internships.sql` adds:

- `internship_skills` relation table.
- `internships.description` → `VARCHAR(4000)`.
- `applications.cover_letter` → `VARCHAR(4000)`.
- `notifications.body` → `VARCHAR(2000)`.
- Application company/status index.

## Concurrency and integrity

- Acceptance runs in a transaction and locks the internship row with `PESSIMISTIC_WRITE`.
- It also locks the student profile row before the one-accepted-internship check.
- The database still enforces `UNIQUE(student_id, internship_id)` on applications.
- Capacity is checked before incrementing `accepted_count`; the database CHECK prevents negative counts.
- Editing slots below the accepted count is rejected.

## Verification evidence

```text
Frontend: lint 0, typecheck 0, 13 tests passed, production build succeeded
Backend:  ./mvnw clean verify -> 40 tests, 0 failures
Flyway:   v4 applied; Hibernate schema validation passed
```

### Runtime (MySQL 8.4.9)

| Flow | Result |
|---|---|
| Company creates posting | 201, `DRAFT`, 1 slot |
| Publish posting | 200, `OPEN` |
| Student search | 200, paged result with skills and live counts |
| Verified student applies | 201 `SUBMITTED` |
| Duplicate application | 409 `ALREADY_APPLIED` |
| Accept before shortlist | 409 `INVALID_APPLICATION_TRANSITION` |
| Shortlist | 200 |
| Accept | 200; posting `acceptedCount=1` |
| Student notifications | shortlisted + accepted entries |
| Second verified student applies | 201 |
| Company shortlists second student | 200 |
| Accept second student on full posting | 409 `INTERNSHIP_FULL` |
| Second student withdraws | 200 `WITHDRAWN` |
| Close / reopen posting | 200 / 200 |
| Edit posting | 200; skills updated |
| Notification mark-read / mark-all | 200 / 204; unread count goes to 0 |

### Browser smoke

- Student opportunities showed the live posting, accepted badge, skills, slots, and deadline.
- Student applications showed the accepted state and company note.
- Student notifications rendered application updates.
- Company postings showed slot/application counts and edit/close actions.
- Company applicants showed both applications with correct statuses.
- No unexpected console errors.

## Issues found and fixed during Phase 3

1. **`Internship` had no public ID setter for tests.** Used `ReflectionTestUtils` in the service test rather than weakening the entity API.
2. **Editing slots could drop below accepted count.** Added an explicit `SLOTS_BELOW_ACCEPTED` conflict guard.
3. **Test files need explicit IDs for audit assertions.** Handled in test setup only.

## Deferred

- Coordinator oversight of postings/applications (Phase 4).
- Notifications pagination and email delivery (Phase 5).
- Application attachments (resume snapshot) (Phase 5).
- Inline posting detail page for students (current UI uses cards).
- Lazy route splitting (bundle still ~528 kB) (Phase 6).
- Testcontainers concurrency integration test; capacity is covered by unit tests and runtime API tests.

## Local run

```bash
cp .env.example .env
docker compose up -d mysql
cd backend && ./mvnw spring-boot:run
cd frontend && npm ci && npm run dev
```

App: `http://localhost:5174` — API: `http://localhost:8080` — Swagger: `http://localhost:8080/swagger-ui.html`.
