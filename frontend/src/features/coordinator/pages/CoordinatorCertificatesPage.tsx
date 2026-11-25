import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Award, Download, RefreshCw, ShieldX, Sparkles } from 'lucide-react'
import { useState } from 'react'

import {
  bulkIssueCoordinatorCertificates,
  downloadCertificate,
  getCoordinatorCertificates,
  getCoordinatorEligibleInterns,
  issueCoordinatorCertificate,
  reissueCertificate,
  revokeCertificate,
} from '@/features/certificates/api'
import type { Certificate, EligibleIntern } from '@/features/certificates/types'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Spinner } from '@/shared/ui/Spinner'

function CertificateAdminCard({
  certificate,
  onDownload,
  onRevoke,
  onReissue,
  busy,
}: {
  certificate: Certificate
  onDownload: (url: string) => void
  onRevoke: (id: number, reason: string) => void
  onReissue: (id: number, reason: string) => void
  busy: boolean
}) {
  const [open, setOpen] = useState(false)
  const [reason, setReason] = useState('')

  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <h2 className="text-base font-bold text-slate-900">{certificate.studentName}</h2>
            <Badge tone={certificate.revoked ? 'danger' : 'success'}>
              {certificate.revoked ? 'Revoked' : 'Active'}
            </Badge>
            {certificate.replacesCertificateId ? (
              <Badge tone="neutral">Reissued</Badge>
            ) : null}
          </div>
          <p className="mt-1 text-sm text-slate-500">
            {certificate.positionTitle} · {certificate.companyName}
          </p>
          <p className="mt-1 font-mono text-xs text-slate-500">{certificate.serial}</p>
          <p className="mt-1 text-xs text-slate-500">
            Verification code <span className="font-semibold">{certificate.verificationCode}</span>{' '}
            · issued {formatDate(certificate.issuedAt)}
          </p>
          {certificate.revoked && certificate.revocationReason ? (
            <p className="mt-2 rounded-lg bg-red-50 px-3 py-2 text-xs text-red-700">
              Revocation reason: {certificate.revocationReason}
            </p>
          ) : null}
        </div>

        <div className="flex flex-wrap gap-2">
          {!certificate.revoked ? (
            <Button
              variant="secondary"
              className="px-3 py-2 text-xs"
              onClick={() => onDownload(certificate.downloadUrl)}
            >
              <Download className="size-3.5" aria-hidden="true" />
              PDF
            </Button>
          ) : null}
          <Button
            variant="secondary"
            className="px-3 py-2 text-xs text-red-700"
            onClick={() => setOpen((value) => !value)}
            disabled={certificate.revoked}
          >
            <ShieldX className="size-3.5" aria-hidden="true" />
            Revoke
          </Button>
          <Button
            variant="secondary"
            className="px-3 py-2 text-xs"
            onClick={() => setOpen((value) => !value)}
          >
            <RefreshCw className="size-3.5" aria-hidden="true" />
            Reissue
          </Button>
        </div>
      </div>

      {open ? (
        <div className="mt-4 space-y-3 rounded-lg border border-amber-200 bg-amber-50 p-3">
          <Input
            label="Reason"
            placeholder="Explain why this certificate is being revoked or reissued"
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            required
          />
          <div className="flex flex-wrap gap-2">
            {!certificate.revoked ? (
              <Button
                variant="secondary"
                className="text-red-700"
                disabled={busy || !reason.trim()}
                onClick={() => onRevoke(certificate.id, reason.trim())}
              >
                Confirm revoke
              </Button>
            ) : null}
            <Button
              disabled={busy || !reason.trim()}
              onClick={() => onReissue(certificate.id, reason.trim())}
              variant="secondary"
            >
              {certificate.revoked
                ? 'Issue replacement certificate'
                : 'Revoke and issue replacement'}
            </Button>
          </div>
          <p className="text-xs text-amber-800">
            Reissuing revokes the current certificate and creates a new serial. The old QR code will
            show the revocation status.
          </p>
        </div>
      ) : null}
    </Card>
  )
}

export function CoordinatorCertificatesPage() {
  const queryClient = useQueryClient()
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const certificatesQuery = useQuery({
    queryKey: ['certificates', 'coordinator'],
    queryFn: getCoordinatorCertificates,
  })
  const eligibleQuery = useQuery({
    queryKey: ['certificates', 'coordinator', 'eligible'],
    queryFn: getCoordinatorEligibleInterns,
  })

  const refresh = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['certificates', 'coordinator'] }),
      queryClient.invalidateQueries({ queryKey: ['certificates', 'coordinator', 'eligible'] }),
    ])
  }

  const issueMutation = useMutation({
    mutationFn: issueCoordinatorCertificate,
    onSuccess: async () => {
      setMessage('Certificate issued.')
      setError(null)
      await refresh()
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const bulkMutation = useMutation({
    mutationFn: bulkIssueCoordinatorCertificates,
    onSuccess: async (issued) => {
      setMessage(
        issued.length === 0
          ? 'No interns were eligible for bulk issuance.'
          : `Bulk issuance issued ${issued.length} certificate${issued.length === 1 ? '' : 's'}.`,
      )
      setError(null)
      await refresh()
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const revokeMutation = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => revokeCertificate(id, reason),
    onSuccess: async () => {
      setMessage('Certificate revoked. Public verification now reports it as invalid.')
      setError(null)
      await refresh()
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const reissueMutation = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => reissueCertificate(id, reason),
    onSuccess: async () => {
      setMessage('Replacement certificate issued with a new serial and QR code.')
      setError(null)
      await refresh()
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const handleDownload = async (url: string) => {
    setError(null)
    try {
      await downloadCertificate(url)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Unable to download this certificate.')
    }
  }

  const certificates = certificatesQuery.data ?? []
  const eligible = eligibleQuery.data ?? []
  const pending = eligible.filter((intern) => intern.eligible && !intern.issued)
  const busy =
    revokeMutation.isPending || reissueMutation.isPending || bulkMutation.isPending

  return (
    <PortalShell
      title="Certificate registry"
      description="Bulk issue, revoke, reissue, and scan-verify completion certificates."
    >
      <div className="space-y-5">
        {message ? <Alert tone="success">{message}</Alert> : null}
        {error ? <Alert tone="error">{error}</Alert> : null}
        {certificatesQuery.isError ? (
          <Alert tone="error">Unable to load the certificate registry.</Alert>
        ) : null}
        {eligibleQuery.isError ? (
          <Alert tone="error">Unable to load certificate eligibility.</Alert>
        ) : null}

        <div className="grid gap-4 sm:grid-cols-3">
          <Card>
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Active</p>
            <p className="mt-2 text-3xl font-bold text-slate-900">
              {certificates.filter((certificate) => !certificate.revoked).length}
            </p>
          </Card>
          <Card>
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Revoked</p>
            <p className="mt-2 text-3xl font-bold text-slate-900">
              {certificates.filter((certificate) => certificate.revoked).length}
            </p>
          </Card>
          <Card>
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              Ready to issue
            </p>
            <p className="mt-2 text-3xl font-bold text-slate-900">{pending.length}</p>
          </Card>
        </div>

        <div className="grid gap-5 xl:grid-cols-[1.25fr_1fr]">
          <div className="space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-lg font-bold text-slate-900">Issued certificates</h2>
              <Button
                onClick={() => bulkMutation.mutate()}
                disabled={bulkMutation.isPending || pending.length === 0}
              >
                <Sparkles className="size-4" aria-hidden="true" />
                {bulkMutation.isPending ? 'Issuing…' : 'Bulk issue all eligible'}
              </Button>
            </div>

            {certificatesQuery.isPending ? (
              <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
                <Spinner />
                Loading registry…
              </div>
            ) : null}

            {!certificatesQuery.isPending && certificates.length === 0 ? (
              <EmptyState
                icon={Award}
                title="No certificates issued"
                description="Sign off a student completion checklist, then issue the certificate here."
              />
            ) : null}

            {certificates.map((certificate) => (
              <CertificateAdminCard
                key={certificate.id}
                certificate={certificate}
                onDownload={handleDownload}
                onRevoke={(id, reason) => revokeMutation.mutate({ id, reason })}
                onReissue={(id, reason) => reissueMutation.mutate({ id, reason })}
                busy={busy}
              />
            ))}
          </div>

          <Card>
            <h2 className="text-lg font-bold text-slate-900">Eligibility</h2>
            <p className="mt-1 text-sm text-slate-500">
              Accepted interns whose completion checklist is signed off.
            </p>

            {eligibleQuery.isPending ? <Spinner className="mt-4" /> : null}
            {!eligibleQuery.isPending && eligible.length === 0 ? (
              <p className="mt-4 text-sm text-slate-500">
                No accepted interns yet. Certificates become available after placement acceptance
                and completion sign-off.
              </p>
            ) : null}

            <div className="mt-4 space-y-2">
              {eligible.map((intern: EligibleIntern) => (
                <div
                  key={intern.applicationId}
                  className="rounded-lg border border-slate-200 px-3 py-2.5"
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <p className="text-sm font-semibold text-slate-800">{intern.studentName}</p>
                      <p className="text-xs text-slate-500">{intern.studentNumber}</p>
                    </div>
                    <Badge
                      tone={
                        intern.issued ? 'neutral' : intern.eligible ? 'success' : 'warning'
                      }
                    >
                      {intern.issued ? 'Issued' : intern.eligible ? 'Ready' : 'Not ready'}
                    </Badge>
                  </div>
                  <p className="mt-1 text-xs text-slate-500">
                    {intern.completedHours} / {intern.requiredHours} hours · checklist{' '}
                    {intern.completionSignedOff ? 'signed off' : 'pending'}
                  </p>
                  {!intern.issued ? (
                    <Button
                      variant="secondary"
                      className="mt-2 px-3 py-1.5 text-xs"
                      disabled={!intern.eligible || issueMutation.isPending}
                      onClick={() => issueMutation.mutate(intern.applicationId)}
                    >
                      Issue certificate
                    </Button>
                  ) : null}
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>
    </PortalShell>
  )
}
