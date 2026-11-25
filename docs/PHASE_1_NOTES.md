# Phase 1 — Foundation & Security

Status: **complete**. This note records what was delivered, how it was verified, and what was deliberately deferred.

## Delivered

| Area | Implementation |
|---|---|
| Monorepo | `frontend/`, `backend/`, root `.env.example`, `docker-compose.yml`, CI workflow |
| Frontend | Vite 8, React 19, TypeScript strict, Tailwind v4, React Router 7, TanStack Query 5 |
| UI foundation | Design tokens, `Button`, `Input`, `Card`, `Alert`, `Badge`, `Spinner`, `EmptyState`, portal shell |
| Auth UI | Login page, session bootstrap, role-aware redirect, protected/role routes, logout |
| Backend | Spring Boot 4.1.3, Java 17, WebMVC, JPA, Security, Validation, Actuator, Flyway |
| Auth | 15-minute JWT access token, rotating 7-day refresh token in an httpOnly cookie, reuse detection |
| RBAC | `@EnableMethodSecurity`, `@PreAuthorize`, `@CurrentUser` principal, role probes |
| Errors | RFC 9457 `ProblemDetail` with stable `code` + field `errors`, no stack traces |
| API docs | springdoc OpenAPI at `/v3/api-docs` and `/swagger-ui.html` (dev only) |
| Database | Flyway `V1__baseline.sql` + `V2__reference_data.sql`, `ddl-auto=validate` |
| Secrets | Env-based config; prod profile requires DB and JWT env vars; dev seed is profile-gated |
| CI | GitHub Actions: frontend lint/typecheck/test/build; backend `./mvnw verify` |

## Endpoints

| Method | Path | Auth |
|---|---|---|
| `POST` | `/api/v1/auth/login` | Public |
| `POST` | `/api/v1/auth/refresh` | Refresh cookie |
| `POST` | `/api/v1/auth/logout` | Refresh cookie |
| `GET` | `/api/v1/auth/me` | Bearer |
| `GET` | `/api/v1/portal/student` | `STUDENT` |
| `GET` | `/api/v1/portal/company` | `COMPANY` |
| `GET` | `/api/v1/portal/coordinator` | `COORDINATOR` |

Public diagnostics: `/actuator/health`, `/actuator/info`, `/v3/api-docs/**`, `/swagger-ui/**`.

## Database

Flyway creates 17 tables: users, student/company/coordinator profiles, refresh tokens, document types/documents, internships, applications, attendance, conversations/participants/messages, announcements, notifications, certificates, audit logs.

Integrity constraints already present:

- `UNIQUE(student_id, internship_id)` on applications.
- `UNIQUE(application_id, work_date)` on attendance.
- `UNIQUE(owner_type, owner_id, document_type_id)` on documents.
- `version` columns on internships and applications for Phase 3 locking.
- FKs, CHECK constraints on all status columns.

## Verification evidence

### Frontend

```text
npm run lint       -> 0 errors
npm run typecheck  -> 0 errors
npm run test       -> 3 files, 8 tests passed
npm run build      -> built successfully
```

### Backend

```text
./mvnw clean verify -> BUILD SUCCESS
Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
```

### Runtime (MySQL 8.4.9)

- Fresh database migrated by Flyway to version 2; restart is a no-op.
- Hibernate schema validation passes (`ddl-auto=validate`).
- Login, refresh, rotation, logout, and reuse detection verified with cURL:

| Check | Result |
|---|---|
| Coordinator login | 200, role `COORDINATOR`, 900 s expiry |
| `/auth/me` with token | 200 |
| Coordinator probe | 200 |
| Student/company probe as coordinator | 403 |
| Unauthenticated `/auth/me` | 401 |
| Refresh rotation | 200, new access token |
| Logout | 204 |
| Refresh after logout | 401 |
| Old refresh token reuse | 401 and the whole family revoked |
| Student login (`2026-0001`) | 200, `studentNumber` returned |
| Company login | 200, `companyId` returned |
| Invalid password | 401 `INVALID_CREDENTIALS` |
| Short password | 400 `VALIDATION_FAILED` with field errors |
| Malformed JSON | 400 `MALFORMED_REQUEST` |
| CORS preflight (`127.0.0.1:5174`) | 200, origin + credentials allowed |

### Browser smoke test

- Opened `http://127.0.0.1:5174/login`.
- Signed in as coordinator → `/coordinator`, dashboard rendered.
- Direct navigation to `/student` as coordinator → redirected back to `/coordinator`.
- Signed out → `/login`.
- Signed in as student → `/student`, student dashboard rendered.
- No unexpected console errors.

## Bugs found and fixed during the gate

1. **Flyway did not run under Boot 4.** Flyway auto-configuration is modularized; added `spring-boot-starter-flyway` so migrations execute before Hibernate validation.
2. **Jackson 2 `ObjectMapper` was not available.** Boot 4 uses Jackson 3; switched the security error writers to `tools.jackson.databind.json.JsonMapper`.
3. **CORS blocked `127.0.0.1`.** Dev defaults now allow both `localhost` and `127.0.0.1` on 5173/5174. Port 5174 is the default because 5173 is already occupied on this machine.
4. **Refresh-token reuse revocation rolled back.** The 401 exception rolled back the family revocation. Added `noRollbackFor = ApiException.class` to `AuthService.refresh` and verified that both the reused and current tokens are rejected afterward.
5. **Spring's built-in ProblemDetails handler shadowed custom errors.** Disabled `spring.mvc.problemdetails.enabled`, kept `@Order(HIGHEST_PRECEDENCE)` on the advice; validation and malformed JSON now use the project error contract.
6. **Windows jar lock during packaging.** The running API holds the jar open; stop the API before `mvn verify`/`package`, then restart.

## Deferred to later phases

- Registration, email verification, password reset (Phase 2).
- Account-status re-check on every access token (currently 15-minute token lifetime).
- Login/refresh rate limiting and lockout (Phase 6 hardening).
- Testcontainers integration tests for transaction and refresh-reuse behavior (Phase 6).
- Lazy route splitting; current bundle is 486 kB (Phase 6).
- Real MySQL service management; `docker compose` is the documented path.

## Local run

```bash
# 1. env
cp .env.example .env

# 2. database (or use an existing MySQL 8)
docker compose up -d mysql

# 3. backend
cd backend
./mvnw spring-boot:run

# 4. frontend
cd frontend
npm ci
npm run dev
```

- App: `http://localhost:5174`
- API: `http://localhost:8080`
- Dev accounts (dev profile only): `coordinator@citu.edu`, `2026-0001`, `company@example.com`; password `ChangeMe123!` unless overridden in `.env`.
