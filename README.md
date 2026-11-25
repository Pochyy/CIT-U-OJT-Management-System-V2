# CIT-U OJT Management System — V2

V2 rebuild of the CIT-U OJT internship management system. The V1 audit and roadmap live in [`V2_ROADMAP.md`](./V2_ROADMAP.md). Phase 1 delivery notes and verification evidence are in [`docs/PHASE_1_NOTES.md`](./docs/PHASE_1_NOTES.md).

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

## Phase 1 scope

- Monorepo scaffold, Tailwind design tokens, routing shell.
- JWT access token + rotating refresh cookie, `@PreAuthorize` RBAC, ownership-ready principal.
- Bean Validation, RFC 9457 error responses, OpenAPI.
- Flyway baseline schema, `ddl-auto=validate`.
- Dev-only seed accounts, CI pipeline.

## Security notes

- Access tokens live in memory only; refresh tokens are httpOnly cookies.
- No credentials are committed; `.env` is ignored.
- The dev seeder is disabled outside the `dev` profile.
