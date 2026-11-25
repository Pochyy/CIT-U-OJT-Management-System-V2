import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, ClipboardCheck, Download, FileText, TrendingUp } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'

import { ApplicationStatusBadge } from '@/features/applications/components/StatusBadges'
import type { ApplicationStatus } from '@/features/applications/types'
import { downloadCoordinatorDtr } from '@/features/attendance/api'
import {
  getCoordinatorStudent,
  updateCoordinatorStudentStatus,
} from '@/features/coordinator/api'
import { AccountStatusBadge, VerificationBadge } from '@/features/coordinator/components/StatusBadges'
import { CoordinatorCompletionPanel } from '@/features/completion/components/CoordinatorCompletionPanel'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { downloadDocument } from '@/features/documents/api'
import { CoordinatorEvaluationPanel } from '@/features/evaluations/components/CoordinatorEvaluationPanel'
import { enrollStudent, getTerms } from '@/features/terms/api'
import { formatDate, formatDateTime } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'

export function CoordinatorStudentDetailPage() {
  const { id } = useParams()
  const studentId = Number(id)
  const queryClient = useQueryClient()
  const [status, setStatus] = useState<string | null>(null)
  const [reason, setReason] = useState('')
  const [selectedTermId, setSelectedTermId] = useState('')
  const [requiredHours, setRequiredHours] = useState('')
  const [message, setMessage] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const detailQuery = useQuery({
    queryKey: ['coordinator', 'student', studentId],
    queryFn: () => getCoordinatorStudent(studentId),
    enabled: Number.isFinite(studentId),
  })
  const termsQuery = useQuery({ queryKey: ['terms'], queryFn: getTerms })

  const statusMutation = useMutation({
    mutationFn: () =>
      updateCoordinatorStudentStatus(
        studentId,
        status ?? detailQuery.data?.student.userStatus ?? 'ACTIVE',
        reason || undefined,
      ),
    onSuccess: async () => {
      setMessage('Student account status updated.')
      setActionError(null)
      setReason('')
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['coordinator', 'student', studentId] }),
        queryClient.invalidateQueries({ queryKey: ['coordinator', 'students'] }),
      ])
    },
    onError: (error: Error) => {
      setMessage(null)
      setActionError(error.message)
    },
  })

  const activeTerm = termsQuery.data?.find((term) => term.active) ?? null
  const effectiveTermId = selectedTermId || (activeTerm ? String(activeTerm.id) : '')

  const enrollMutation = useMutation({
    mutationFn: () =>
      enrollStudent(Number(effectiveTermId), {
        studentId,
        requiredHours: requiredHours ? Number(requiredHours) : undefined,
        status: 'ACTIVE',
      }),
    onSuccess: async () => {
      setMessage('Student enrolled in the selected term.')
      setActionError(null)
      setRequiredHours('')
      await queryClient.invalidateQueries({ queryKey: ['coordinator', 'student', studentId] })
    },
    onError: (error: Error) => {
      setMessage(null)
      setActionError(error.message)
    },
  })

  const data = detailQuery.data
  const progress = data?.progress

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
      title="Student record"
      description="Profile, document verification, applications, placement progress, and certificates."
    >
      <div className="space-y-5">
        <Link
          to="/coordinator/students"
          className="inline-flex items-center gap-2 text-sm font-semibold text-brand-800 hover:text-brand-600"
        >
          <ArrowLeft className="size-4" aria-hidden="true" />
          Back to students
        </Link>

        {detailQuery.isError ? (
          <Alert tone="error">Unable to load this student record.</Alert>
        ) : null}

        {detailQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading student record…
          </div>
        ) : null}

        {data ? (
          <>
            {message ? <Alert tone="success">{message}</Alert> : null}
            {actionError ? <Alert tone="error">{actionError}</Alert> : null}

            <Card>
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <h2 className="text-xl font-bold text-slate-900">
                    {[data.student.firstName, data.student.lastName].filter(Boolean).join(' ') ||
                      data.student.studentNumber}
                  </h2>
                  <p className="mt-1 text-sm text-slate-500">
                    {data.student.studentNumber}
                    {data.student.email ? ` · ${data.student.email}` : ''}
                  </p>
                  <p className="mt-1 text-sm text-slate-500">
                    {data.student.program ?? 'Program not set'}
                    {data.student.yearLevel ? ` · Year ${data.student.yearLevel}` : ''}
                    {data.student.department ? ` · ${data.student.department}` : ''}
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <AccountStatusBadge status={data.student.userStatus} />
                  <VerificationBadge status={data.student.verificationStatus} />
                  <Button
                    variant="secondary"
                    className="px-2.5 py-1.5 text-xs"
                    onClick={async () => {
                      setActionError(null)
                      try {
                        await downloadCoordinatorDtr(studentId)
                      } catch (error) {
                        setActionError(
                          error instanceof Error ? error.message : 'Unable to download DTR.',
                        )
                      }
                    }}
                  >
                    <Download className="size-3.5" aria-hidden="true" />
                    DTR
                  </Button>
                </div>
              </div>

              <dl className="mt-5 grid gap-4 text-sm sm:grid-cols-3">
                <div>
                  <dt className="text-slate-500">Phone</dt>
                  <dd className="mt-1 font-medium text-slate-800">{data.student.phone ?? '—'}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">Registered</dt>
                  <dd className="mt-1 font-medium text-slate-800">{formatDate(data.student.createdAt)}</dd>
                </div>
                <div>
                  <dt className="text-slate-500">User ID</dt>
                  <dd className="mt-1 font-mono text-xs text-slate-600">#{data.student.userId}</dd>
                </div>
              </dl>
            </Card>

            <div className="grid gap-5 lg:grid-cols-[1.4fr_1fr]">
              <Card>
                <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                  <TrendingUp className="size-5 text-brand-700" aria-hidden="true" />
                  Placement progress
                </h2>
                {progress ? (
                  <>
                    <p className="mt-1 text-sm text-slate-500">
                      {progress.companyName} · {progress.positionTitle}
                    </p>
                    <div className="mt-5 h-3 overflow-hidden rounded-full bg-slate-100">
                      <div
                        className="h-full rounded-full bg-brand-700"
                        style={{ width: `${Math.min(100, progress.progressPercent)}%` }}
                      />
                    </div>
                    <p className="mt-1 text-xs text-slate-500">
                      {progress.completedHours} / {progress.requiredHours} hours ·{' '}
                      {progress.progressPercent}%
                    </p>
                    <dl className="mt-5 grid gap-4 text-sm sm:grid-cols-3">
                      <div>
                        <dt className="text-slate-500">Attendance</dt>
                        <dd className="mt-1 font-semibold text-slate-900">{progress.attendanceRate}%</dd>
                      </div>
                      <div>
                        <dt className="text-slate-500">Present / late</dt>
                        <dd className="mt-1 font-semibold text-slate-900">
                          {progress.presentDays} / {progress.lateDays}
                        </dd>
                      </div>
                      <div>
                        <dt className="text-slate-500">Absences</dt>
                        <dd className="mt-1 font-semibold text-slate-900">{progress.absentDays}</dd>
                      </div>
                    </dl>
                  </>
                ) : (
                  <p className="mt-4 text-sm text-slate-500">
                    No accepted placement yet. Progress appears after a company accepts an application.
                  </p>
                )}
              </Card>

              <Card>
                <h2 className="text-lg font-bold text-slate-900">Account status</h2>
                <p className="mt-1 text-sm text-slate-500">
                  Suspending an account signs the student out of all devices.
                </p>
                <div className="mt-4 space-y-3">
                  <Select
                    label="New status"
                    value={status ?? data.student.userStatus}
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
                  <h2 className="text-lg font-bold text-slate-900">OJT enrollment & placement</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Term enrollment, supervisor, and MOA status for this student.
                  </p>
                </div>
                {data.enrollment ? (
                  <Badge tone={data.enrollment.status === 'ACTIVE' ? 'success' : 'warning'}>
                    {data.enrollment.status}
                  </Badge>
                ) : null}
              </div>

              {data.enrollment ? (
                <dl className="mt-4 grid gap-4 text-sm sm:grid-cols-3">
                  <div>
                    <dt className="text-slate-500">Term</dt>
                    <dd className="mt-1 font-semibold text-slate-900">{data.enrollment.termName}</dd>
                  </div>
                  <div>
                    <dt className="text-slate-500">Required hours</dt>
                    <dd className="mt-1 font-semibold text-slate-900">{data.enrollment.requiredHours}</dd>
                  </div>
                  <div>
                    <dt className="text-slate-500">Enrolled</dt>
                    <dd className="mt-1 font-semibold text-slate-900">
                      {formatDate(data.enrollment.enrolledAt)}
                    </dd>
                  </div>
                </dl>
              ) : (
                <p className="mt-4 rounded-lg border border-dashed border-slate-300 p-4 text-sm text-slate-500">
                  This student is not enrolled in an academic term yet.
                </p>
              )}

              {data.placement ? (
                <div className="mt-4 rounded-lg bg-slate-50 p-4">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <p className="text-sm font-semibold text-slate-800">
                      {data.placement.positionTitle} · {data.placement.companyName}
                    </p>
                    <div className="flex flex-wrap gap-2">
                      <Badge tone={data.placement.status === 'ACTIVE' ? 'success' : 'neutral'}>
                        {data.placement.status}
                      </Badge>
                      <Badge
                        tone={
                          data.placement.moaStatus === 'VALID'
                            ? 'success'
                            : data.placement.moaStatus === 'NOT_SET'
                              ? 'warning'
                              : 'danger'
                        }
                      >
                        MOA {data.placement.moaStatus.replaceAll('_', ' ').toLowerCase()}
                      </Badge>
                    </div>
                  </div>
                  <p className="mt-2 text-xs text-slate-500">
                    Supervisor: {data.placement.supervisorName ?? 'Not assigned'} · Start{' '}
                    {formatDate(data.placement.startDate)} · End{' '}
                    {data.placement.endDate ? formatDate(data.placement.endDate) : 'ongoing'}
                  </p>
                  <p className="mt-1 text-xs text-slate-500">
                    {data.placement.completedHours} / {data.placement.requiredHours} hours ·{' '}
                    {data.placement.progressPercent}%
                  </p>
                </div>
              ) : null}

              <form
                className="mt-4 grid gap-3 sm:grid-cols-[1fr_180px_auto]"
                onSubmit={(event) => {
                  event.preventDefault()
                  enrollMutation.mutate()
                }}
              >
                <Select
                  label="Enroll in term"
                  value={effectiveTermId}
                  onChange={(event) => setSelectedTermId(event.target.value)}
                  disabled={!termsQuery.data?.length}
                >
                  {termsQuery.data?.map((term) => (
                    <option key={term.id} value={term.id}>
                      {term.name} {term.active ? '(active)' : ''}
                    </option>
                  ))}
                </Select>
                <Input
                  label="Required hours"
                  type="number"
                  min={1}
                  step={0.5}
                  placeholder={activeTerm ? String(activeTerm.requiredHours) : '486'}
                  value={requiredHours}
                  onChange={(event) => setRequiredHours(event.target.value)}
                />
                <div className="flex items-end">
                  <Button
                    type="submit"
                    disabled={enrollMutation.isPending || !effectiveTermId}
                  >
                    {enrollMutation.isPending ? 'Saving…' : 'Enroll / update'}
                  </Button>
                </div>
              </form>
              {!termsQuery.isPending && !termsQuery.data?.length ? (
                <p className="mt-2 text-xs text-slate-500">
                  Create an academic term first from{' '}
                  <Link to="/coordinator/terms" className="font-semibold text-brand-800">
                    Academic terms
                  </Link>
                  .
                </p>
              ) : null}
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
              <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                <FileText className="size-5 text-brand-700" aria-hidden="true" />
                Applications
              </h2>
              {data.applications.length === 0 ? (
                <EmptyState
                  icon={FileText}
                  title="No applications"
                  description="This student has not submitted any internship applications."
                />
              ) : (
                <div className="mt-4 overflow-x-auto">
                  <table className="w-full min-w-[620px] text-left text-sm">
                    <thead className="text-[11px] uppercase tracking-wide text-slate-500">
                      <tr>
                        <th className="pb-3 font-semibold">Position</th>
                        <th className="pb-3 font-semibold">Company</th>
                        <th className="pb-3 font-semibold">Status</th>
                        <th className="pb-3 font-semibold">Applied</th>
                        <th className="pb-3 font-semibold">Decided</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {data.applications.map((application) => (
                        <tr key={application.id}>
                          <td className="py-3 font-medium text-slate-800">{application.positionTitle}</td>
                          <td className="py-3 text-slate-600">{application.companyName}</td>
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

            {progress ? (
              <CoordinatorEvaluationPanel applicationId={progress.applicationId} />
            ) : null}

            {progress ? <CoordinatorCompletionPanel studentId={studentId} /> : null}

            <Card>
              <h2 className="text-lg font-bold text-slate-900">Certificates</h2>
              {data.certificates.length === 0 ? (
                <p className="mt-2 text-sm text-slate-500">No certificates issued for this student.</p>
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
                          {certificate.companyName} · {certificate.positionTitle} · issued{' '}
                          {formatDate(certificate.issuedAt)}
                        </p>
                      </div>
                      <div className="flex items-center gap-2">
                        {certificate.revoked ? (
                          <Badge tone="danger">
                            Revoked
                            {certificate.revocationReason ? `: ${certificate.revocationReason}` : ''}
                          </Badge>
                        ) : (
                          <Badge tone="success">{certificate.verificationCode}</Badge>
                        )}
                        <Link
                          to={`/verify-certificate?code=${certificate.verificationCode}`}
                          className="text-xs font-semibold text-brand-800 hover:text-brand-600"
                        >
                          Verify
                        </Link>
                      </div>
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
