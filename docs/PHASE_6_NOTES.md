# Phase 6 — Hardening & Release

Status: **complete**. This note records the release-hardening work, evidence, and remaining operational steps.

## Delivered

| Area | Implementation |
|---|---|
| Route splitting | All page routes lazy-loaded; main entry chunk reduced from ~595 kB to ~250 kB |
| Login protection | Per-IP + identifier failure window; 5 failures / 15 minutes → `429 TOO_MANY_ATTEMPTS` |
| Token hygiene | Scheduled purge of expired refresh tokens (daily 03:00) |
| Production config | Prod profile requires DB, JWT secret, and CORS origin env values; seed disabled |
| Integration test | Testcontainers MySQL auth flow: login, refresh rotation, reuse detection, `/auth/me` |
| E2E test | Playwright: coordinator login/queue/sign-out and student role-guard redirect |
| CI | Frontend, backend, and E2E jobs; backend job runs the Testcontainers test |
| Docker | Backend multi-stage image (non-root runtime), frontend Nginx image, full Compose stack |
| Lighthouse | Accessibility 100, Best Practices 100, SEO 100 after adding `robots.txt` |
| Release docs | This note plus `docs/RUNBOOK.md` |

## Bundles after lazy loading

```text
index entry       250.11 kB  (77.61 kB gzip)
schemas chunk     118.62 kB  (36.03 kB gzip)
createLucideIcon  104.41 kB  (34.85 kB gzip)
page chunks        4–11 kB each
```

The previous single 595 kB chunk is gone. Icons and the zod/react-hook-form schemas remain shared chunks and are the next optimization target.

## Verification evidence

```text
Frontend: lint 0 errors, typecheck 0 errors, 13 Vitest tests passed
Backend:  64 tests, 0 failures, 1 skipped locally (Testcontainers requires Docker)
Playwright: 2 passed in Chromium against the local stack
Lighthouse (production preview, login):
  Accessibility   100
  Best Practices  100
  SEO             100
```

The Testcontainers test is skipped locally because Docker is not installed on this machine; the CI runner has Docker and executes it.

## CI jobs

- **Frontend:** `npm ci`, lint, typecheck, Vitest, build.
- **Backend:** `./mvnw -B verify`; Testcontainers MySQL integration test runs when Docker is available.
- **E2E:** MySQL service, backend boot + health wait, Playwright Chromium installation, auth/role smoke tests.

## Release checklist

1. Copy `.env.example` to `.env` and replace `APP_JWT_SECRET`.
2. Set `APP_CORS_ALLOWED_ORIGINS` to the real frontend origin.
3. Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`; run Flyway via application startup.
4. Use `APP_STORAGE_PROVIDER=s3` with a private bucket for production files.
5. Keep `APP_SEED_ENABLED=false` outside local development.
6. Set `APP_MAIL_ENABLED=true` and the `SPRING_MAIL_*` values if email is required.
7. Run `docker compose up --build -d` or deploy the images separately.
8. Verify `/actuator/health`, login, and one portal smoke flow.

## Issues found and fixed

1. **Testcontainers modules were mixed with core 2.0.5.** Pinned the Testcontainers BOM property to `1.21.4` so core, MySQL, and JUnit modules align.
2. **Vitest collected the Playwright spec.** Excluded `e2e/**` from the Vitest config.
3. **Lighthouse SEO dropped to 0.8.** Vite served the SPA fallback for `robots.txt`; added a valid `frontend/public/robots.txt`.
4. **`npm run preview` did not exist.** Added the script for production-build previews and Lighthouse.
5. **Lazy route declarations triggered Fast Refresh warnings.** They are warnings only; lint exits 0. The router can be split into a route-only module later.

## Remaining limitations

- Docker images and Compose were not executed locally because Docker is unavailable on this machine; CI does not build the images (E2E uses the source stack).
- SMTP delivery is not exercised against a live provider.
- E2E covers authentication and role guards, not every feature flow.
- No load/soak testing or dependency-vulnerability gate yet.
- Messaging remains polling-based; WebSocket is optional future work.
- Shared icon/form chunks can be split further.

## Commands

```bash
# unit/slice tests
cd frontend && npm run test
cd backend && ./mvnw test

# integration test (Docker required; otherwise skipped)
cd backend && ./mvnw verify

# E2E (backend + MySQL must be running)
cd frontend && npm run test:e2e

# production preview + Lighthouse
cd frontend && npm run build && npm run preview -- --port 4173
```

See `docs/RUNBOOK.md` for operations and troubleshooting.
