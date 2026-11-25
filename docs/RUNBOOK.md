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

Port 5174 is used because 5173 is often occupied by another local app. Change `frontend/vite.config.ts` and CORS env together if you move it.

## Seeded development accounts

`dev` profile, seed enabled:

| Role | Login | Password |
|---|---|---|
| Coordinator | `coordinator@citu.edu` | `ChangeMe123!` |
| Student | `2026-0001` | `ChangeMe123!` |
| Company | `company@example.com` | `ChangeMe123!` |

Seeding is idempotent and disabled in the `prod` profile. Change these values through environment variables for shared environments.

## Database and migrations

- Flyway owns the schema (`backend/src/main/resources/db/migration`).
- `spring.jpa.hibernate.ddl-auto=validate`; never switch to `update` in a deployed environment.
- Migrations: V1 baseline, V2 document types, V3 student verification/invites, V4 internships, V5 messaging/announcements sizes.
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

`AuthFlowIntegrationTest` is skipped when Docker is unavailable (`@Testcontainers(disabledWithoutDocker = true)`).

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
| CORS error | The frontend origin must be in `APP_CORS_ALLOWED_ORIGINS`. |
| E2E cannot connect | Start the backend and MySQL; `npm run test:e2e` starts Vite automatically. |

## Production notes

- Set `SPRING_PROFILES_ACTIVE=prod`.
- Required: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_JWT_SECRET`, `APP_CORS_ALLOWED_ORIGINS`.
- `APP_SEED_ENABLED` must be false.
- Set `APP_STORAGE_PROVIDER=s3` and private bucket settings.
- Enable email only after configuring `SPRING_MAIL_*`.
- Terminate TLS at the proxy; cookies are `Secure` in prod.
- Keep `/actuator/health` available to the load balancer; do not expose other actuator endpoints publicly.
