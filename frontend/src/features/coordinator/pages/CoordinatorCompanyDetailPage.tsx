import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, BriefcaseBusiness, ClipboardCheck, FileText, ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'

import { ApplicationStatusBadge } from '@/features/applications/components/StatusBadges'
import type { ApplicationStatus } from '@/features/applications/types'
import {
  getCoordinatorCompany,
  updateCoordinatorCompanyMoa,
  updateCoordinatorCompanyStatus,
  updateCoordinatorCompanyVerification,
} from '@/features/coordinator/api'
import { AccountStatusBadge, VerificationBadge } from '@/features/coordinator/components/StatusBadges'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { downloadDocument } from '@/features/documents/api'
import { formatDate, formatDateTime } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'

export function CoordinatorCompanyDetailPage() {
  const { id } = useParams()
  const companyId = Number(id)
  const queryClient = useQueryClient()
  const [status, setStatus] = useState<string | null>(null)
  const [verification, setVerification] = useState<string | null>(null)
  const [reason, setReason] = useState('')
  const [moaReference, setMoaReference] = useState<string | null>(null)
  const [moaFrom, setMoaFrom] = useState<string | null>(null)
  const [moaUntil, setMoaUntil] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const detailQuery = useQuery({
    queryKey: ['coordinator', 'company', companyId],
    queryFn: () => getCoordinatorCompany(companyId),
    enabled: Number.isFinite(companyId),
  })

  const invalidate = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['coordinator', 'company', companyId] }),
      queryClient.invalidateQueries({ queryKey: ['coordinator', 'companies'] }),
    ])
  }

  const statusMutation = useMutation({
    mutationFn: () =>
      updateCoordinatorCompanyStatus(
        companyId,
        status ?? detailQuery.data?.company.userStatus ?? 'ACTIVE',
        reason || undefined,
      ),
    onSuccess: async () => {
      setMessage('Company account status updated.')
      setActionError(null)
      setReason('')
      await invalidate()
    },
    onError: (error: Error) => {
      setMessage(null)
      setActionError(error.message)
    },
  })

  const verificationMutation = useMutation({
    mutationFn: () =>
      updateCoordinatorCompanyVerification(
        companyId,
        verification ?? detailQuery.data?.company.verificationStatus ?? 'PENDING',
        reason || undefined,
      ),
    onSuccess: async () => {
      setMessage('Company verification status updated.')
      setActionError(null)
      setReason('')
      await invalidate()
    },
    onError: (error: Error) => {
      setMessage(null)
      setActionError(error.message)
    },
  })

  const moaMutation = useMutation({
    mutationFn: () =>
      updateCoordinatorCompanyMoa(companyId, {
        reference: (moaReference ?? detailQuery.data?.company.moaReference) || undefined,
        validFrom: (moaFrom ?? detailQuery.data?.company.moaValidFrom) || undefined,
        validUntil: (moaUntil ?? detailQuery.data?.company.moaValidUntil) || undefined,
      }),
    onSuccess: async () => {
      setMessage('MOA validity updated.')
      setActionError(null)
      setMoaReference(null)
      setMoaFrom(null)
      setMoaUntil(null)
      await invalidate()
    },
    onError: (error: Error) => {
      setMessage(null)
      setActionError(error.message)
    },
  })

  const data = detailQuery.data

  const handleDownload = async (url: string) => {
    setActionError(null)
    try {
      await downloadDocument(url)
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'Unable to download this file.')
    }
  }

  return (
    <PortalShell
      title="Company record"
      description="Company profile, verification, postings, applications, and issued certificates."
    >
      <div className="space-y-5">
        <Link
          to="/coordinator/companies"
          className="inline-flex items-center gap-2 text-sm font-semibold text-brand-800 hover:text-brand-600"
        >
          <ArrowLeft className="size-4" aria-hidden="true" />
          Back to companies
        </Link>

        {detailQuery.isError ? (
          <Alert tone="error">Unable to load this company record.</Alert>
        ) : null}

        {detailQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading company record…
          </div>
        ) : null}

        {data ? (
          <>
            {message ? <Alert tone="success">{message}</Alert> : null}
            {actionError ? <Alert tone="error">{actionError}</Alert> : null}

            <Card>
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <h2 className="text-xl font-bold text-slate-900">{data.company.companyName}</h2>
                  <p className="mt-1 text-sm text-slate-500">{data.company.email ?? 'No email'}</p>
                  <p className="mt-1 text-sm text-slate-500">
                    {data.company.industry ?? 'Industry not set'}
                    {data.company.companySize ? ` · ${data.company.companySize}` : ''}
                    {data.company.address ? ` · ${data.company.address}` : ''}
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <AccountStatusBadge status={data.company.userStatus} />
                  <VerificationBadge status={data.company.verificationStatus} />
                </div>
              </div>
              {data.company.about ? (
                <p className="mt-4 max-w-3xl text-sm leading-relaxed text-slate-600">{data.company.about}</p>
              ) : null}
              <dl className="mt-5 grid gap-4 text-sm sm:grid-cols-3">
                <div>
                  <dt className="text-slate-500">Website</dt>
                  <dd className="mt-1 font-medium text-slate-800">{data.company.website ?? '—'}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">Verified</dt>
                  <dd className="mt-1 font-medium text-slate-800">{formatDate(data.company.verifiedAt)}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">User ID</dt>
                  <dd className="mt-1 font-mono text-xs text-slate-600">#{data.company.userId}</dd>
                </div>
              </dl>
            </Card>

            <div className="grid gap-5 lg:grid-cols-2">
              <Card>
                <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                  <ShieldCheck className="size-5 text-brand-700" aria-hidden="true" />
                  Verification status
                </h2>
                <p className="mt-1 text-sm text-slate-500">
                  Directly override the aggregate document verification state.
                </p>
                <div className="mt-4 space-y-3">
                  <Select
                    label="Verification"
                    value={verification ?? data.company.verificationStatus}
                    onChange={(event) => setVerification(event.target.value)}
                  >
                    <option value="PENDING">Pending</option>
                    <option value="VERIFIED">Verified</option>
                    <option value="REJECTED">Rejected</option>
                  </Select>
                  <Input
                    label="Reason (optional)"
                    value={reason}
                    onChange={(event) => setReason(event.target.value)}
                    placeholder="Shown in the audit log"
                  />
                  <Button
                    fullWidth
                    onClick={() => verificationMutation.mutate()}
                    disabled={verificationMutation.isPending}
                  >
                    {verificationMutation.isPending ? 'Updating…' : 'Update verification'}
                  </Button>
                </div>
              </Card>

              <Card>
                <h2 className="text-lg font-bold text-slate-900">Account status</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Suspending an account signs the company out of all devices.
                </p>
                <div className="mt-4 space-y-3">
                  <Select
                    label="New status"
                    value={status ?? data.company.userStatus}
                    onChange={(event) => setStatus(event.target.value)}
                  >
                    <option value="ACTIVE">Active</option>
                    <option value="SUSPENDED">Suspended</option>
                    <option value="INACTIVE">Inactive</option>
                  </Select>
                  <Input
                    label="Reason (optional)"
                    value={reason}
                    onChange={(event) => setReason(event.target.value)}
                    placeholder="Shown in the audit log"
                  />
                  <Button
                    fullWidth
                    onClick={() => statusMutation.mutate()}
                    disabled={statusMutation.isPending}
                  >
                    {statusMutation.isPending ? 'Updating…' : 'Update account status'}
                  </Button>
                </div>
              </Card>
            </div>

            <Card>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold text-slate-900">MOA validity</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Active MOA dates are required before a company can accept a new intern.
                  </p>
                </div>
                <Badge
                  tone={
                    !data.company.moaValidUntil
                      ? 'warning'
                      : new Date(data.company.moaValidUntil) < new Date()
                        ? 'danger'
                        : 'success'
                  }
                >
                  {!data.company.moaValidUntil
                    ? 'Not set'
                    : new Date(data.company.moaValidUntil) < new Date()
                      ? 'Expired'
                      : 'Valid'}
                </Badge>
              </div>
              <form
                className="mt-4 grid gap-3 sm:grid-cols-[1fr_170px_170px_auto]"
                onSubmit={(event) => {
                  event.preventDefault()
                  moaMutation.mutate()
                }}
              >
                <Input
                  label="MOA reference"
                  placeholder="CITU-MOA-2026-001"
                  value={moaReference ?? data.company.moaReference ?? ''}
                  onChange={(event) => setMoaReference(event.target.value)}
                />
                <Input
                  label="Valid from"
                  type="date"
                  value={moaFrom ?? data.company.moaValidFrom ?? ''}
                  onChange={(event) => setMoaFrom(event.target.value)}
                />
                <Input
                  label="Valid until"
                  type="date"
                  value={moaUntil ?? data.company.moaValidUntil ?? ''}
                  onChange={(event) => setMoaUntil(event.target.value)}
                />
                <div className="flex items-end">
                  <Button type="submit" disabled={moaMutation.isPending}>
                    {moaMutation.isPending ? 'Saving…' : 'Save MOA'}
                  </Button>
                </div>
              </form>
            </Card>

            <Card>
              <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                <ClipboardCheck className="size-5 text-brand-700" aria-hidden="true" />
                Documents
              </h2>
              <div className="mt-4 space-y-2">
                {data.documents.length === 0 ? (
                  <p className="text-sm text-slate-500">No document requirements configured.</p>
                ) : null}
                {data.documents.map((document) => (
                  <div
                    key={document.typeCode}
                    className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-slate-200 px-3 py-2.5"
                  >
                    <div>
                      <p className="text-sm font-semibold text-slate-800">{document.name}</p>
                      <p className="text-xs text-slate-500">
                        {document.uploaded ? document.originalName : 'Not uploaded'}
                        {document.reviewedAt ? ` · reviewed ${formatDate(document.reviewedAt)}` : ''}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <VerificationBadge status={document.status} />
                      {document.downloadUrl ? (
                        <Button
                          variant="secondary"
                          className="px-2.5 py-1.5 text-xs"
                          onClick={() => void handleDownload(document.downloadUrl!)}
                        >
                          Download
                        </Button>
                      ) : null}
                    </div>
                  </div>
                ))}
              </div>
            </Card>

            <Card>
              <h2 className="text-lg font-bold text-slate-900">Company supervisors</h2>
              {data.supervisors.length === 0 ? (
                <p className="mt-2 text-sm text-slate-500">
                  No supervisors configured. The company can add them from its Supervisors page.
                </p>
              ) : (
                <div className="mt-4 grid gap-2 sm:grid-cols-2">
                  {data.supervisors.map((supervisor) => (
                    <div
                      key={supervisor.id}
                      className="rounded-lg border border-slate-200 px-3 py-2.5"
                    >
                      <p className="text-sm font-semibold text-slate-800">
                        {supervisor.firstName} {supervisor.lastName}
                      </p>
                      <p className="text-xs text-slate-500">
                        {supervisor.position ?? 'Supervisor'} · {supervisor.email}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </Card>

            <Card>
              <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                <BriefcaseBusiness className="size-5 text-brand-700" aria-hidden="true" />
                Postings
              </h2>
              {data.postings.length === 0 ? (
                <p className="mt-2 text-sm text-slate-500">This company has no internship postings.</p>
              ) : (
                <div className="mt-4 overflow-x-auto">
                  <table className="w-full min-w-[640px] text-left text-sm">
                    <thead className="text-[11px] uppercase tracking-wide text-slate-500">
                      <tr>
                        <th className="pb-3 font-semibold">Position</th>
                        <th className="pb-3 font-semibold">Status</th>
                        <th className="pb-3 font-semibold">Slots</th>
                        <th className="pb-3 font-semibold">Deadline</th>
                        <th className="pb-3 font-semibold">Applications</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {data.postings.map((posting) => (
                        <tr key={posting.id}>
                          <td className="py-3">
                            <p className="font-medium text-slate-800">{posting.positionTitle}</p>
                            <p className="text-xs text-slate-500">{posting.department}</p>
                          </td>
                          <td className="py-3">
                            <Badge
                              tone={
                                posting.status === 'OPEN'
                                  ? 'success'
                                  : posting.status === 'DRAFT'
                                    ? 'warning'
                                    : 'neutral'
                              }
                            >
                              {posting.status}
                            </Badge>
                          </td>
                          <td className="py-3 text-slate-600">
                            {posting.acceptedCount} / {posting.totalSlots}
                          </td>
                          <td className="py-3 text-xs text-slate-500">{formatDate(posting.deadline)}</td>
                          <td className="py-3 text-slate-600">{posting.applicationsCount}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>

            <Card>
              <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                <FileText className="size-5 text-brand-700" aria-hidden="true" />
                Applications
              </h2>
              {data.applications.length === 0 ? (
                <EmptyState
                  icon={FileText}
                  title="No applications"
                  description="No students have applied to this company's postings yet."
                />
              ) : (
                <div className="mt-4 overflow-x-auto">
                  <table className="w-full min-w-[680px] text-left text-sm">
                    <thead className="text-[11px] uppercase tracking-wide text-slate-500">
                      <tr>
                        <th className="pb-3 font-semibold">Student</th>
                        <th className="pb-3 font-semibold">Position</th>
                        <th className="pb-3 font-semibold">Status</th>
                        <th className="pb-3 font-semibold">Applied</th>
                        <th className="pb-3 font-semibold">Decided</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {data.applications.map((application) => (
                        <tr key={application.id}>
                          <td className="py-3">
                            <p className="font-medium text-slate-800">{application.studentName}</p>
                            <p className="text-xs text-slate-500">{application.studentNumber}</p>
                          </td>
                          <td className="py-3 text-slate-600">{application.positionTitle}</td>
                          <td className="py-3">
                            <ApplicationStatusBadge status={application.status as ApplicationStatus} />
                          </td>
                          <td className="py-3 text-xs text-slate-500">{formatDate(application.appliedAt)}</td>
                          <td className="py-3 text-xs text-slate-500">
                            {formatDateTime(application.decidedAt)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>

            <Card>
              <h2 className="text-lg font-bold text-slate-900">Issued certificates</h2>
              {data.certificates.length === 0 ? (
                <p className="mt-2 text-sm text-slate-500">No certificates issued by this company.</p>
              ) : (
                <div className="mt-4 space-y-2">
                  {data.certificates.map((certificate) => (
                    <div
                      key={certificate.id}
                      className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-slate-200 px-3 py-2.5"
                    >
                      <div>
                        <p className="text-sm font-semibold text-slate-800">{certificate.serial}</p>
                        <p className="text-xs text-slate-500">
                          {certificate.studentName} · {certificate.positionTitle} · issued{' '}
                          {formatDate(certificate.issuedAt)}
                        </p>
                      </div>
                      <Link
                        to={`/verify-certificate?code=${certificate.verificationCode}`}
                        className="text-xs font-semibold text-brand-800 hover:text-brand-600"
                      >
                        Verify
                      </Link>
                    </div>
                  ))}
                </div>
              )}
            </Card>
          </>
        ) : null}
      </div>
    </PortalShell>
  )
}
