# Runbook

## Prerequisites

- Node.js 22+
- Java 17
- MySQL 8.4 (local service or Docker)
- Docker Desktop (optional; required for the full Compose stack and Testcontainers)

## Local development

```bash
cp .env.example .env
# edit APP_JWT_SECRET and database values

docker compose up -d mysql

cd backend
./mvnw spring-boot:run

cd ../frontend
npm ci
npm run dev
```

- App: `http://localhost:5174`
- API: `http://localhost:8080`
- Swagger: `http://localhost:8080/swagger-ui.html` (dev only)
- Health: `http://localhost:8080/actuator/health`
- Public certificate verification: `http://localhost:5174/verify-certificate`

Port 5174 is used because 5173 is often occupied by another local app. Change `frontend/vite.config.ts` and CORS env together if you move it.

## Seeded development accounts

`dev` profile, seed enabled:

| Role | Login | Password |
|---|---|---|
| Coordinator | `coordinator@citu.edu` | `ChangeMe123!` |
| Student | `2026-0001` or `student2026@citu.edu` | `ChangeMe123!` |
| Company | `company@example.com` | `ChangeMe123!` |

Seeding is idempotent and disabled in the `prod` profile. Change these values through environment variables for shared environments. On startup the dev seeder also backfills the demo student's email if the local row predates Phase 7. It creates an active `OJT 2026-2027` term, enrolls the demo student, links the demo placement, and gives the demo company a valid MOA.

## Account recovery in development

Email delivery is disabled by default (`APP_MAIL_ENABLED=false`). In the `dev` profile, the API logs the verification and reset links instead of sending them:

```text
DEV email to student2026@citu.edu | Reset your CIT-U OJT password | ...
http://localhost:5174/reset-password?token=...
```

Copy the link into the browser to complete the flow. Links expire after 30 minutes (reset) or 24 hours (verification) and can only be used once. Set `APP_FRONTEND_URL` if the frontend is not on `http://localhost:5174`.

## Database and migrations

- Flyway owns the schema (`backend/src/main/resources/db/migration`).
- `spring.jpa.hibernate.ddl-auto=validate`; never switch to `update` in a deployed environment.
- Migrations: V1 baseline, V2 document types, V3 student verification/invites, V4 internships, V5 messaging/announcements sizes, V6 account lifecycle, V7 terms/placements, V8 attendance supervision, V9 evaluations/completion/certificate lifecycle.
- Backup: `mysqldump --single-transaction ojt_v2 > ojt_v2.sql`
- Restore: `mysql ojt_v2 < ojt_v2.sql`

## Tests

```bash
cd frontend
npm run lint
npm run typecheck
npm run test          # Vitest, excludes e2e/
npm run build

cd ../backend
./mvnw verify         # includes Testcontainers test when Docker is available

cd ../frontend
npm run test:e2e      # requires backend + MySQL + Playwright Chromium
```

`AuthFlowIntegrationTest` is skipped when Docker is unavailable (`@Testcontainers(disabledWithoutDocker = true)`). The Playwright suite covers authentication, role guards, profile editing, session revocation, company/coordinator profiles, coordinator directories, the audit log, academic terms, supervisors, placements, student leave/timesheets/journals/DTR, company review pages, evaluation templates, the certificate registry, forgot password, and public certificate verification.

## Full Docker stack

```bash
cp .env.example .env
# replace APP_JWT_SECRET; keep APP_SEED_ENABLED=true only for local demo
docker compose up --build -d
docker compose logs -f backend
```

- Frontend: `http://localhost:5174`
- API: `http://localhost:8080`
- Uploads persist in the `uploads` volume.
- MySQL persists in `mysql_data`.

Note: the Compose stack runs the `dev` Spring profile for seeded demo access. Use a production profile and managed MySQL/S3 for a real deployment.

## Common issues

| Symptom | Fix |
|---|---|
| `Port 5173 already in use` | Use 5174 (default) or change the Vite port and `APP_CORS_ALLOWED_ORIGINS`. |
| `Port 8080 already in use` | Stop the old API process or change `APP_PORT`. |
| `Schema validation: missing table` | Flyway did not run; confirm `spring-boot-starter-flyway` is on the classpath and the DB is reachable. |
| `Table 'flyway_schema_history' already exists` | Do not mix manual schema creation with Flyway on the same database. |
| Windows `mvn verify` cannot rename the jar | Stop the running API first; Windows locks the jar. |
| Login returns 429 | Five failed attempts in 15 minutes for that IP + identifier; wait for the window. |
| Password reset/verification link returns 400 | The token was already used or expired; request a new link. |
| No reset/verification email arrives | With mail disabled in dev, read the `DEV email` / `token=` lines in the API log; otherwise configure `SPRING_MAIL_*`. |
| Student has no email | Sign in and add one from Profile; students without an email cannot self-service a reset. |
| Acceptance returns `COMPANY_MOA_EXPIRED` | A coordinator must update the company MOA validity from the company record. |
| Supervisor list is empty | The company adds supervisors from `/company/supervisors` before assigning placements. |
| Timesheet approval fails with a locked-week error | Approved weeks cannot be corrected; reject/reopen is not supported yet. |
| DTR generation fails | Confirm the student has an accepted placement and the date range is under 370 days. |
| Leave is still counted absent | Leave must be approved by the company or coordinator before it affects calculations. |
| Certificate issuance returns `COMPLETION_INCOMPLETE` | The coordinator must sign off documents, hours, all three evaluations, exit interview, and clearance from the student record. |
| Public verification says revoked | A coordinator revoked the serial. Reissue from the certificate registry; the old QR code stays revoked. |
| Reissue returns `COMPLETION_INCOMPLETE` | Reissue still requires a signed-off completion checklist; fix the checklist first. |
| CORS error | The frontend origin must be in `APP_CORS_ALLOWED_ORIGINS`. |
| E2E cannot connect | Start the backend and MySQL; `npm run test:e2e` starts Vite automatically. |

## Production notes

- Set `SPRING_PROFILES_ACTIVE=prod`.
- Required: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_JWT_SECRET`, `APP_CORS_ALLOWED_ORIGINS`, `APP_FRONTEND_URL`.
- `APP_SEED_ENABLED` must be false.
- Set `APP_STORAGE_PROVIDER=s3` and private bucket settings.
- Enable email only after configuring `SPRING_MAIL_*`; reset and verification links use `APP_FRONTEND_URL`.
- Email verification is currently a prompt, not a login gate. Enforce it only after every production account has a deliverable email address.
- `/verify-certificate` and `/api/v1/certificates/verify/**` are intentionally public; keep the rest of the coordinator console authenticated.
- Certificate eligibility is checklist-based: the coordinator signs off documents, hours, all three evaluations, exit interview, and clearance before issuance. Revoke with a reason; reissue creates a new serial and QR code while the old serial stays revoked.
- Keep `APP_FRONTEND_URL` accurate: it is embedded in certificate QR codes and in email links. A wrong value produces QR codes that point at the wrong host.
- Terminate TLS at the proxy; cookies are `Secure` in prod.
- Keep `/actuator/health` available to the load balancer; do not expose other actuator endpoints publicly.
