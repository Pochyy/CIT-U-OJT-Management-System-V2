# Phase 11 - Evaluations, Completion & Certificate Lifecycle

Status: **complete**. This phase closes the OJT loop from evaluation to verifiable certification.

## Delivered

| Area | Implementation |
|---|---|
| Evaluation templates | Coordinator creates role-specific rubrics (student, supervisor, coordinator) with weighted criteria and one active template per role. |
| Weighted scoring | Each submission is normalized to a 0-100 percentage: `sum(score / maxScore * weight) / sum(weight) * 100`. |
| Student self-evaluation | Students submit the active student rubric for their accepted placement. |
| Supervisor evaluation | Company users submit the active supervisor rubric for accepted interns. |
| Coordinator evaluation | Coordinators submit the active coordinator rubric per application. |
| Completion checklist | Aggregates required documents, completed hours, all three evaluations, exit interview, and clearance. |
| Completion sign-off | Coordinator signs off only when documents, hours, and all evaluations are complete; exit interview and clearance are tracked separately. |
| Certificate eligibility | New issuance requires a signed-off completion checklist **and** completed required hours. |
| Certificate registry | Coordinator view of every certificate, including revoked and replacement records. |
| Revocation | Coordinator revokes with a mandatory reason; the public verification page reports the certificate as invalid. |
| Reissue | Replaces an active certificate (or an already revoked one) with a new serial, verification code, and `replacesCertificateId` link. |
| Bulk issuance | Issues certificates for every eligible intern whose checklist is signed off and who has no active certificate. |
| QR verification | Generated PDFs embed a QR code pointing at `/verify-certificate?code=...`; the public API is unchanged. |
| Evaluation UI | New pages for student self-evaluation, company evaluations, coordinator templates, and certificate registry; completion/evaluation panels on the coordinator student record. |
| Migration | Flyway `V9` for templates, criteria, evaluations, scores, completion sign-offs, and certificate lifecycle columns. |

## Endpoints

| Method | Path | Auth |
|---|---|---|
| GET/POST | `/api/v1/coordinator/evaluation-templates` | Coordinator |
| POST | `/api/v1/coordinator/evaluation-templates/{id}/activate` | Coordinator |
| GET/POST | `/api/v1/student/evaluations` | Student |
| GET | `/api/v1/student/evaluations/form` | Student |
| GET/POST | `/api/v1/company/evaluations` | Company |
| GET | `/api/v1/company/evaluations/form?applicationId=` | Company |
| GET | `/api/v1/coordinator/evaluations/{applicationId}` | Coordinator |
| GET | `/api/v1/coordinator/evaluations/{applicationId}/form` | Coordinator |
| POST | `/api/v1/coordinator/evaluations/{applicationId}` | Coordinator |
| GET | `/api/v1/coordinator/students/{studentId}/completion` | Coordinator |
| POST | `/api/v1/coordinator/students/{studentId}/completion/signoff` | Coordinator |
| GET | `/api/v1/coordinator/certificates` | Coordinator |
| GET | `/api/v1/coordinator/certificates/eligible` | Coordinator |
| POST | `/api/v1/coordinator/certificates/issue` | Coordinator |
| POST | `/api/v1/coordinator/certificates/bulk-issue` | Coordinator |
| POST | `/api/v1/coordinator/certificates/{id}/revoke` | Coordinator |
| POST | `/api/v1/coordinator/certificates/{id}/reissue` | Coordinator |
| GET | `/api/v1/certificates/verify/{code}` | Public |

## Frontend routes

- `/student/evaluations` - student self-evaluation.
- `/company/evaluations` - supervisor evaluation by accepted placement.
- `/coordinator/evaluation-templates` - rubric authoring and activation.
- `/coordinator/certificates` - registry, eligibility, bulk issue, revoke, and reissue.
- `/coordinator/students/:id` - now includes the coordinator evaluation and completion checklist panels.
- `/verify-certificate` - now distinguishes valid, revoked, and unknown codes.

## Verification evidence

```text
Backend:   134 tests, 0 failures, 3 skipped locally (Testcontainers requires Docker)
Frontend:  14 Vitest tests passed
E2E:       17 Playwright tests passed
Build:     production build succeeded, 257.71 kB entry (79.35 kB gzip)
Flyway:    V9 applied to local MySQL 8.4; schema validation passed; health UP
PDF:       reissued certificate downloaded, 2,587 bytes, %PDF- header, QR embedded
```

Manual API smoke test against the running stack:

| Check | Result |
|---|---|
| Create STUDENT/SUPERVISOR/COORDINATOR rubrics | 201, each template active |
| Student self-evaluation | 201, weighted total 80.0% |
| Company supervisor evaluation | 201, weighted total 80.0% |
| Coordinator evaluation | 201, weighted total 80.0% |
| Completion checklist before sign-off | documents/hours/evaluations true, exit/clearance false, signed off false |
| Completion sign-off | signed off true, signer `OJT Coordinator` |
| Certificate revocation | revoked true; public verify `valid=false`, reason returned |
| Certificate reissue | new serial, `replacesCertificateId` points at the revoked certificate |
| Public verification of replacement | `valid=true` with the new serial |
| Eligibility after sign-off | `eligible=true`, `completionSignedOff=true`, `issued=true` |

## Behavior details

- A rubric can only be used by its role; the active template must match the evaluator role.
- Every criterion must be scored exactly once, within `0..maxScore`; duplicate or missing criteria are rejected.
- One evaluation per application and role is enforced. Switching templates does not allow resubmission.
- Company evaluations are restricted to applications the company owns and that are `ACCEPTED`.
- The completion checklist derives documents and hours from existing services rather than trusting client input.
- Sign-off is reversible: unchecking the exit interview or clearance clears `signedOffAt`, which also blocks new issuance.
- Revocation never deletes the PDF or the certificate row; downloads and public verification are blocked instead.
- Reissuing an active certificate revokes it first, then creates a linked replacement; any later issuance for an application with a revoked predecessor is also linked to it.
- Bulk issuance skips interns who are not signed off or who already have an active certificate.
- The QR code encodes `APP_FRONTEND_URL + /verify-certificate?code=<code>`; the existing public verification API serves the result.

## Known limitations

- Company supervisors still do not have login accounts; company users submit the supervisor evaluation on their behalf.
- No draft/save for evaluations; a submission is final.
- Scores are stored as a percentage; there is no CIT-U numeric/letter grade transmutation or rubric version pinning beyond the template row.
- Certificate signatories are not configurable; the PDF prints the issuer's display name.
- Revocation and reissue send in-app notifications only; no email is sent.
- The QR image is not a digitally signed PDF; verification still depends on the registry API.
- Bulk issuance runs synchronously in the request and is intended for small cohorts.
- Revoked PDFs remain in storage; only access is blocked.

## Next phase

Natural follow-ups are supervisor accounts and a supervisor portal, configurable grade transmutation and certificate signatories, evaluation reopen/amend flows, background bulk issuance, and email notifications for certificate lifecycle events.
