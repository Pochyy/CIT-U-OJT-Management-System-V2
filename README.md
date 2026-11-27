# CIT-U OJT Management System — V2

V2 rebuild of the CIT-U OJT internship management system. The V1 audit and roadmap live in [`V2_ROADMAP.md`](./V2_ROADMAP.md). The consolidated before/after, verification, and readiness report is [`docs/FINAL_REPORT.md`](./docs/FINAL_REPORT.md). Delivery notes: [`docs/PHASE_1_NOTES.md`](./docs/PHASE_1_NOTES.md) through [`docs/PHASE_11_NOTES.md`](./docs/PHASE_11_NOTES.md). Operations and troubleshooting: [`docs/RUNBOOK.md`](./docs/RUNBOOK.md).

Canonical repository: [`Pochyy/CIT-U-OJT-Management-System-V2`](https://github.com/Pochyy/CIT-U-OJT-Management-System-V2).

## Stack

| Layer | Technology |
|---|---|
| Frontend | Vite, React 19, TypeScript (strict), Tailwind CSS v4, TanStack Query v5, React Router v7 |
| Backend | Spring Boot 4.1, Java 17, Spring Security (JWT), Spring Data JPA, Bean Validation, Flyway, MySQL 8 |
| API docs | springdoc-openapi (dev profile) |

## Repository layout

```
frontend/       Vite + React + TypeScript
backend/        Spring Boot API
docs/           Architecture decisions and runbooks
docker-compose.yml
.env.example
```

## Local setup

### 1. Environment

```bash
cp .env.example .env
```

Edit `.env`. At minimum replace `APP_JWT_SECRET` with a random value of 64+ characters.

### 2. Database

```bash
docker compose up -d mysql
```

Or point `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` at an existing MySQL 8 instance. Flyway migrates the schema on startup.

### 3. Backend

```bash
cd backend
./mvnw spring-boot:run
```

API: `http://localhost:8080` — Swagger UI: `http://localhost:8080/swagger-ui.html` (dev profile).

### 4. Frontend

```bash
cd frontend
npm ci
npm run dev
```

App: `http://localhost:5174`.

## Full Docker stack

```bash
cp .env.example .env
# replace APP_JWT_SECRET before starting
docker compose up --build -d
```

Frontend: `http://localhost:5174` — API: `http://localhost:8080`. The Compose stack runs the `dev` profile with seeded demo accounts. See the runbook for production settings.

## Verification

```bash
cd frontend
npm run lint
npm run typecheck
npm run test
npm run build

cd ../backend
./mvnw verify   # Testcontainers integration test runs when Docker is available

cd ../frontend
npm run test:e2e  # requires backend + MySQL + Playwright Chromium
```

## Current scope (Phases 1–10)

- Monorepo scaffold, Tailwind design tokens, lazy-loaded routing shell.
- JWT access token + rotating refresh cookie, `@PreAuthorize` RBAC, ownership-ready principal.
- Bean Validation, RFC 9457 error responses, OpenAPI.
- Flyway baseline schema, `ddl-auto=validate`.
- Student and company self-registration; invite-only coordinator onboarding.
- Unified document pipeline: upload, private download, coordinator queue, atomic review, audit trail, aggregate verification status.
- Local/S3 storage adapter and 10 MB PDF/PNG/JPEG validation.
- Internship postings with draft/open/closed lifecycle, search, pagination, and company ownership.
- Student applications with cover letters, duplicate protection, withdrawal, and state tracking.
- Company shortlist/accept/reject decisions with row-locked slot capacity and one-accepted-internship rule.
- In-app notifications for applications, decisions, and withdrawals.
- Attendance clock-in/out with idempotency, Manila timezone, late status, derived absences, hours ledger, and coordinator CSV export.
- Role-scoped messaging, announcement authoring/feeds, server-generated certificates with public verification, and optional email delivery.
- Login rate limiting, refresh-token cleanup, production config guards, Docker packaging, Testcontainers integration test, Playwright E2E, and a small initial bundle.
- Account lifecycle: email verification, password reset/change, role-aware profiles/settings, session listing and revocation.
- Coordinator console: searchable student/company directories, records, suspend/reactivate, verification overrides, live dashboards, audit viewer, and public certificate verification.
- Academic terms, OJT enrollment, placement lifecycle, company supervisors, and MOA validity checks.
- Term holidays, leave requests, weekly timesheets with corrections and locking, DTR PDFs, and weekly journals.
- Dev-only seed accounts, CI pipeline.

## CI

GitHub Actions runs three jobs on `main` (and on `v2` during the migration): frontend lint/typecheck/Vitest/build, backend `mvn verify`, and a Playwright E2E job against a MySQL service.

## Storage

`APP_STORAGE_PROVIDER=local` writes to `backend/uploads` (gitignored). `s3` uses a private S3-compatible bucket; set `APP_S3_BUCKET`, `APP_S3_REGION`, and optionally `APP_S3_ENDPOINT` for MinIO. Files are streamed through authenticated endpoints, never exposed as public URLs.

## Security notes

- Access tokens live in memory only; refresh tokens are httpOnly cookies.
- Login, password-reset, and email-verification requests are rate-limited; expired refresh and account tokens are purged daily.
- Passwords require at least 10 characters with upper/lowercase, a number, and a symbol.
- Email verification links and password-reset links are single-use and expire after 24 hours / 30 minutes respectively.
- Changing or resetting a password revokes every refresh-token family for the account.
- Suspending or deactivating an account revokes every refresh-token family immediately.
- Coordinator status and verification actions are audited with before/after values and a reason.
- Accepting an application is blocked when the company's configured MOA is expired or not yet active.
- Document and certificate access are owner-checked; coordinators can review all submissions.
- Public certificate verification exposes only registry data, never files or account details.
- No production credentials are committed; `.env` is ignored and the prod profile fails fast without DB, JWT, CORS, and frontend URL env vars.
- The dev seeder is disabled outside the `dev` profile.
- Email delivery is optional and disabled by default. In the dev profile, disabled mail logs the verification/reset link to the API log.
