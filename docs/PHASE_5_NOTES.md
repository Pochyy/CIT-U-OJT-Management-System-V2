# Phase 5 — Messaging, Announcements & Certificates

Status: **complete**. This note records the delivered flows, evidence, and remaining work.

## Delivered

| Area | Implementation |
|---|---|
| Messaging model | Conversations, participants, messages, last-read timestamps |
| Contacts | Role-scoped: students see their companies + coordinators; companies see applicants + coordinators; coordinators see students + companies |
| Inbox | Conversation list, unread counts, last message, participant thread |
| Send | Participant-checked messages, notification to the recipient, polling UI |
| Read state | Mark conversation read; unread count updates |
| Announcements | Coordinator CRUD, audience (all/student/company/coordinator), expiry, audience-filtered feeds |
| Certificates | Company issuance after required hours, server-generated PDF, serial + verification code, private download |
| Verification | Public endpoint `GET /api/v1/certificates/verify/{code}` |
| Email | Optional SMTP gateway; disabled by default with a safe log fallback |
| UI | Shared inbox, student/company announcement feed, coordinator announcement authoring, student/company certificate screens |

## API added

| Method | Path | Role |
|---|---|---|
| `GET` | `/api/v1/messages/contacts` | Authenticated |
| `GET` | `/api/v1/messages/conversations` | Authenticated |
| `POST` | `/api/v1/messages/conversations` | Authenticated |
| `GET` | `/api/v1/messages/conversations/{id}/messages` | Participant |
| `POST` | `/api/v1/messages/conversations/{id}/messages` | Participant |
| `POST` | `/api/v1/messages/conversations/{id}/read` | Participant |
| `GET` | `/api/v1/announcements` | Authenticated |
| `GET/POST/PUT/DELETE` | `/api/v1/coordinator/announcements[/{id}]` | Coordinator |
| `GET` | `/api/v1/company/certificates/eligible` | Company |
| `POST` | `/api/v1/company/certificates` | Company |
| `GET` | `/api/v1/company/certificates` | Company |
| `GET` | `/api/v1/student/certificates` | Student |
| `GET` | `/api/v1/certificates/{id}/download` | Owner/coordinator |
| `GET` | `/api/v1/certificates/verify/{code}` | Public |

## Database

`V5__phase_5_engagement.sql`:

- `messages.body` and `announcements.body` sized to `VARCHAR(4000)`.
- Unread lookup index on messages.

The messaging, announcement, and certificate tables already existed and are now mapped end to end. No new tables were required.

## Messaging rules

- A conversation is always created with exactly two participants.
- Only allowed contacts can be messaged.
- Non-participants receive `403 NOT_A_PARTICIPANT`.
- Messages are private and only returned to participants.
- Unread count excludes the current user's own sent messages.
- Email notification is attempted only when `app.mail.enabled=true` and a mail sender exists.

## Certificate rules

- Only accepted applications from the issuing company can receive a certificate.
- Required hours come from `internships.required_hours`; incomplete hours return `409 HOURS_INCOMPLETE`.
- One certificate per application (`UNIQUE(application_id)`).
- Serial and verification code are unique.
- PDFs are generated server-side with OpenPDF and stored privately.
- Student, issuing company, coordinator, and admin can download; other users get 403.
- Public verification returns student, company, position, hours, issue date, and `valid=true`.

## Verification evidence

```text
Frontend: lint 0, typecheck 0, 13 tests passed, production build succeeded
Backend:  ./mvnw clean verify -> 61 tests, 0 failures
Flyway:   v5 applied; Hibernate validation passed
```

### Runtime (MySQL 8.4.9)

| Flow | Result |
|---|---|
| Student contacts | Company + two coordinators |
| Start conversation | 201, conversation 1 |
| Company inbox | 1 unread, last message shown |
| Company replies | 201 |
| Student thread | 2 messages, correct senders |
| Mark read | 204 |
| Coordinator reads another participant's thread | 403 |
| Coordinator creates announcement | 201 |
| Student/company feeds | Announcement visible |
| Certificate before hours | 409 `HOURS_INCOMPLETE` |
| Hours completed (test data) | Eligible at 486/486 |
| Issue certificate | 201, serial + verification code |
| Public verify | 200 `valid=true` |
| Student download | 200 `%PDF-` document (1,471 bytes) |
| Other student download | 403 |
| Messaging/announcement/certificate browser pages | Rendered with live data, no unexpected console errors |

### Email

`APP_MAIL_ENABLED=false` by default; notifications log the email path without sending. When enabled and `spring.mail.*` is configured, the SMTP gateway sends the same title/body as plain text. SMTP delivery has not been exercised against a live provider yet.

## Issues found and fixed

1. **OpenPDF 3.0.6 requires Java 21** — the project targets Java 17, so pinned OpenPDF `2.0.3` (Java 17-compatible) and restored the `com.lowagie` imports.
2. **Messaging test expected two participant writes** — starting a conversation also updates the sender's last-read timestamp, so three writes are correct; test adjusted.
3. **Certificate hours were intentionally zero in the environment** — verified the 409 guard, then completed hours in test data and issued successfully.
4. **PowerShell 5.1 lacks `-AsByteStream`** — verified the PDF header with .NET instead of `Get-Content`.

## Deferred

- WebSocket/STOMP live messaging (current UI polls).
- Message attachments.
- Email templates, retries, and SMTP integration test.
- Coordinator announcement editing UI (API supports update; UI currently creates/deletes).
- Certificate verification UI page (public API exists).
- Certificate revocation and re-issuance.
- Notifications pagination.

## Local run

```bash
cp .env.example .env
docker compose up -d mysql
cd backend && ./mvnw spring-boot:run
cd frontend && npm ci && npm run dev
```

App: `http://localhost:5174` — API: `http://localhost:8080` — Swagger: `http://localhost:8080/swagger-ui.html`.

To enable email, set `APP_MAIL_ENABLED=true` and `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`.
