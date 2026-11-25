# Phase 7 — Account Lifecycle & Self-Service

Status: **complete**. This phase closes the account-recovery and profile dead ends left after Phase 6.

## Delivered

| Area | Implementation |
|---|---|
| Password change | Authenticated endpoint verifies the current password, enforces the policy, revokes every refresh-token family, and clears the refresh cookie. |
| Forgot / reset password | Public request endpoint always returns 204; known emails receive a single-use 30-minute link. Reset revokes all sessions and is rejected on reuse. |
| Email verification | Registration issues a 24-hour verification token. Public verify/resend endpoints; `UserSummary` exposes `emailVerified`; UI shows a persistent banner until verified. |
| Password policy | 10–72 characters, upper/lowercase, number, and special character. Applied to registration, reset, and change. |
| Profiles | Role-aware `GET/PUT /api/v1/profile` for student, company, coordinator, and admin names. Students without an email can add one for recovery. |
| Session management | List active families, mark the current device, revoke one family, revoke other devices, or revoke all devices. |
| Security page | Password change, email verification resend, and active-session management. |
| Navigation | Student `Profile`, company `Company profile`, coordinator `Profile`, and `Security` links now resolve to real pages. |
| Data model | Flyway `V6` adds `users.email_verified_at` and the `account_tokens` table; existing accounts are backfilled as verified. |
| Seed data | Demo student now has `student2026@citu.edu`; existing local demo rows are backfilled by the idempotent seeder. |
| Audit | `EMAIL_VERIFIED`, `PASSWORD_CHANGE`, `PASSWORD_RESET`, `PROFILE_UPDATE`, and session-revocation events. |

## Endpoints

| Method | Path | Auth |
|---|---|---|
| POST | `/api/v1/auth/forgot-password` | Public |
| POST | `/api/v1/auth/reset-password` | Public |
| POST | `/api/v1/auth/change-password` | Authenticated |
| POST | `/api/v1/auth/verify-email` | Public |
| POST | `/api/v1/auth/verify-email/resend` | Public |
| GET | `/api/v1/auth/sessions` | Authenticated |
| DELETE | `/api/v1/auth/sessions/{familyId}` | Authenticated |
| POST | `/api/v1/auth/sessions/revoke-others` | Authenticated |
| POST | `/api/v1/auth/sessions/revoke-all` | Authenticated |
| GET / PUT | `/api/v1/profile` | Authenticated |

## Security behavior

- Account tokens are random 256-bit values; only the SHA-256 hash is stored.
- Issuing a new token invalidates outstanding tokens of the same purpose.
- Password reset tokens expire after 30 minutes; verification tokens after 24 hours.
- Reusing a consumed reset/verification token returns `400`.
- Password reset/change revokes all refresh-token families; the current access token remains valid for its short TTL, but refresh is denied.
- Request endpoints are rate-limited per IP + email; verification/reset submissions are rate-limited per IP.
- Unknown forgot-password emails return the same 204 response as known emails.
- Token links are only logged when mail is disabled **and** the `dev` profile is active.

## Frontend routes

- `/forgot-password`
- `/reset-password?token=…`
- `/verify-email?token=…`
- `/student/profile`
- `/company/profile`
- `/coordinator/profile`
- `/settings`

## Verification evidence

```text
Backend:   91 tests, 0 failures, 3 skipped locally (Testcontainers requires Docker)
Frontend:  14 Vitest tests passed
E2E:       6 Playwright tests passed (auth, role guard, profile, sessions, forgot password)
Build:     production build succeeded, 251.65 kB entry (78.00 kB gzip)
Flyway:    V6 applied to local MySQL 8.4; schema validation passed
```

Manual API checks against the running stack:

| Check | Result |
|---|---|
| Student login by student number | 200, `emailVerified=true`, seeded email visible |
| Profile GET/PUT | 200; phone updated and reverted |
| Sessions with cookie | 1 active family, `current=true` |
| Revoke other devices | 204; current session remains |
| Password reset link from dev log | 204; token single-use |
| Reset token reuse | 400 |
| Login with temporary reset password | 200 |
| Change password back / restore login | 204 / 200 |
| Student registration with email | 201 |
| Verification link from dev log | 204 |
| Login after verification | 200, `emailVerified=true` |
| Disposable verification account cleanup | succeeded via MySQL |

## Issues found and fixed

1. **Students had no email at all.** Student registration now accepts an optional email, the demo seeder backfills one, and students can add an email from their profile for recovery.
2. **The E2E session assertion matched two headings.** Scoped the assertion to the `Active sessions` heading.
3. **Reset/verification tokens are multi-line email bodies in the log.** Manual verification must read the line containing `reset-password?token=` or `verify-email?token=`, not the first `DEV email` line.
4. **Existing accounts would have been unverified after migration.** V6 backfills `email_verified_at` from `created_at`, and the dev seeder verifies seeded accounts.

## Known limitations

- Email verification is tracked and prompted, but login is **not** blocked for unverified accounts yet. Enforcement should land with a verified-email policy decision.
- Student email is optional at registration. A student without an email cannot self-service a password reset until they add one.
- Email addresses are read-only after they are set. Changing an existing email needs a dedicated re-verification flow.
- SMTP delivery is still not tested against a live provider; dev uses logged links.
- No coordinator-assisted password reset or user invitation for students yet.
- Password policy applies to new/changed passwords; legacy passwords remain valid until changed.
- Rate limiting remains in-memory and single-instance.
- No 2FA, SSO, or session geolocation.

## Commands

```bash
cd backend && ./mvnw test          # unit tests
cd backend && ./mvnw verify        # Testcontainers integration tests when Docker is available
cd frontend && npm run test        # Vitest
cd frontend && npm run test:e2e    # backend + MySQL + Playwright Chromium
```

## Next phase

Phase 8 is the coordinator console: student/company directories, account suspend/reactivate, live dashboards, audit viewer, and the public certificate verification page.
