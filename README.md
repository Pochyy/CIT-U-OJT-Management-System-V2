# CIT-U OJT Management System — V2

V2 rebuild of the CIT-U OJT internship management system. The V1 audit and roadmap live in [`V2_ROADMAP.md`](./V2_ROADMAP.md). Delivery notes and verification evidence: [`docs/PHASE_1_NOTES.md`](./docs/PHASE_1_NOTES.md), [`docs/PHASE_2_NOTES.md`](./docs/PHASE_2_NOTES.md), [`docs/PHASE_3_NOTES.md`](./docs/PHASE_3_NOTES.md), [`docs/PHASE_4_NOTES.md`](./docs/PHASE_4_NOTES.md), and [`docs/PHASE_5_NOTES.md`](./docs/PHASE_5_NOTES.md).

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

## Verification

```bash
cd frontend
npm run lint
npm run typecheck
npm run test
npm run build

cd ../backend
./mvnw verify
```

## Current scope (Phases 1–5)

- Monorepo scaffold, Tailwind design tokens, routing shell.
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
- Dev-only seed accounts, CI pipeline.

## Storage

`APP_STORAGE_PROVIDER=local` writes to `backend/uploads` (gitignored). `s3` uses a private S3-compatible bucket; set `APP_S3_BUCKET`, `APP_S3_REGION`, and optionally `APP_S3_ENDPOINT` for MinIO. Files are streamed through authenticated endpoints, never exposed as public URLs.

## Security notes

- Access tokens live in memory only; refresh tokens are httpOnly cookies.
- Document access is owner-checked; coordinators can review all submissions.
- No production credentials are committed; `.env` is ignored and the prod profile fails fast without env vars.
- The dev seeder is disabled outside the `dev` profile.
