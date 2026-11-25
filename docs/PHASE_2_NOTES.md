# Phase 2 — Registration, Invites & Unified Verification

Status: **complete**. This note records what was delivered, how it was verified, and what remains.

## Delivered

| Area | Implementation |
|---|---|
| Student registration | Self-service with student number, name, program, phone, BCrypt password |
| Company registration | Self-service with company/contact details and pending verification |
| Coordinator onboarding | Invite-only, single-use, 7-day expiry, hashed token, audited |
| Coordinator invite UI | Create invite, one-time link, copy action, invite history with server-computed status |
| Unified document model | One pipeline for student and company documents, unique owner/type constraint |
| Upload | Multipart PDF/PNG/JPEG, 10 MB cap, magic-byte validation, checksum |
| Storage | `StorageService` port, local adapter, private S3 adapter with path-style endpoint support |
| Coordinator queue | Status and owner filters, owner display names, file size/date, download |
| Review | Approve/reject with notes, transactional, optimistic lock, audit entry |
| Aggregate verification | Required documents drive `PENDING`/`VERIFIED`/`REJECTED`; user becomes `ACTIVE` only when all required docs are verified |
| Private download | Owner or coordinator only; streams the stored file, never a public path |
| Audit | `audit_logs` entries for registration, invite creation, upload, and review |
| UI | Student requirements, company verification, coordinator queue + review modal, registration tabs |

## API added

| Method | Path | Role |
|---|---|---|
| `POST` | `/api/v1/auth/register/student` | Public |
| `POST` | `/api/v1/auth/register/company` | Public |
| `POST` | `/api/v1/auth/register/coordinator` | Public (invite token) |
| `GET` | `/api/v1/auth/invites/{token}` | Public |
| `GET` | `/api/v1/student/documents` | Student |
| `POST` | `/api/v1/student/documents/{typeCode}/upload` | Student |
| `GET` | `/api/v1/company/documents` | Company |
| `POST` | `/api/v1/company/documents/{typeCode}/upload` | Company |
| `GET` | `/api/v1/coordinator/documents?status=&ownerType=` | Coordinator |
| `POST` | `/api/v1/coordinator/documents/{id}/review` | Coordinator |
| `GET` | `/api/v1/documents/{id}/download` | Owner or coordinator |
| `POST` | `/api/v1/coordinator/invites` | Coordinator |
| `GET` | `/api/v1/coordinator/invites` | Coordinator |

## Database

`V3__phase_2_verification.sql` adds:

- `student_profiles.verification_status`, `verified_at`.
- `coordinator_invites` (email, token hash, inviter, expiry, used_at/by).
- `idx_documents_status_created`.

Existing `documents` table is now used end to end. The document pipeline no longer has parallel tables or client-generated paths.

## Storage

- Default: `APP_STORAGE_PROVIDER=local`, `APP_STORAGE_LOCAL_ROOT=./uploads` (gitignored).
- S3: set `APP_STORAGE_PROVIDER=s3` plus `APP_S3_BUCKET`, `APP_S3_REGION`, optional `APP_S3_ENDPOINT` and `APP_S3_KEY_PREFIX`.
- Files are streamed through authenticated controller endpoints. Buckets can remain private.
- Old files are deleted on replacement; failed DB writes delete the newly stored file.

## Verification evidence

### Automated

```text
Frontend: lint 0, typecheck 0, 13 tests passed, production build succeeded
Backend:  ./mvnw clean verify -> 25 tests, 0 failures
Flyway:   v3 applied; Hibernate schema validation passed
```

### Runtime (MySQL 8.4.9)

| Flow | Result |
|---|---|
| Coordinator login | 200 |
| Create coordinator invite | 201, 43-char token, 7-day expiry |
| Validate invite | 200 with invited email |
| Register invited coordinator | 201, role `COORDINATOR`, status `ACTIVE` |
| Reuse invite | 410 `INVITE_USED` |
| New coordinator login | 200 |
| Student list requirements | 5 required types |
| Student upload all 5 | 5 × 201 `PENDING`, stored under `backend/uploads` |
| Coordinator pending queue | 5 student rows with owner name/number |
| Review all 5 | 200 each, `VERIFIED`, reviewer recorded |
| Student aggregate | `/auth/me` → `ACTIVE`; all 5 docs `VERIFIED` |
| Student download own file | 200, original bytes |
| Second student download | 403 |
| Company upload all 4 | 4 × 201 `PENDING` |
| Company review all 4 | 4 × 200 `VERIFIED` |
| Company aggregate | `/auth/me` → `ACTIVE` |
| Audit log | 9 uploads, 10 reviews, 1 invite, 1 coordinator registration, 1 student registration |
| Local storage | 9 files, checksums persisted |

### Browser smoke

- Student requirements page showed 5/5 uploaded and verified, with download/replace controls.
- Coordinator queue showed the pending company MOA with owner details.
- Review modal accepted notes and approved the document; the pending queue emptied.
- Coordinator dashboard rendered the invite card and invite history.
- Public registration page rendered student/company/coordinator tabs and validation.
- No unexpected console errors.

## Issues found and fixed during Phase 2

1. **`CompanyProfile` has no email property.** Email is canonical on `users`; registration now sets only the user email.
2. **Java 17 does not have `List.getFirst()`.** Test uses `get(0)`.
3. **PowerShell UTF-8 BOM broke a Java test file.** Re-saved without BOM.
4. **Client-side `Date.now()` in render was flagged by React lint.** Invite status is now computed server-side (`PENDING`/`USED`/`EXPIRED`).
5. **Upload stored the file before loading the existing row.** Reordered so DB work happens before storage; a failed read cannot orphan a file.
6. **Initial review calls returned 400.** That was shell JSON escaping, not the API; using a JSON file returned 200 and persisted the review.

## Deferred

- Email delivery for invites/decisions (Phase 5).
- Rate limiting and account-status checks per request (Phase 6).
- S3 integration test against MinIO (needs deployment target).
- Document preview (PDF viewer) — download is implemented.
- Pagination for the verification queue (Phase 3/4 scale).
- Testcontainers integration tests (Phase 6).

## Local run

```bash
cp .env.example .env
docker compose up -d mysql
cd backend && ./mvnw spring-boot:run
cd frontend && npm ci && npm run dev
```

App: `http://localhost:5174` — API: `http://localhost:8080` — Swagger: `http://localhost:8080/swagger-ui.html`.

Dev accounts: `coordinator@citu.edu`, `2026-0001`, `company@example.com`; password `ChangeMe123!` unless overridden.
