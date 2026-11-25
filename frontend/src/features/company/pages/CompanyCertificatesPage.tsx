import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Award, CheckCircle2, Download } from 'lucide-react'
import { useState } from 'react'

import {
  downloadCertificate,
  getCompanyCertificates,
  getEligibleInterns,
  issueCertificate,
} from '@/features/certificates/api'
import { CertificateCard } from '@/features/certificates/components/CertificateCard'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function CompanyCertificatesPage() {
  const queryClient = useQueryClient()
  const [error, setError] = useState<string | null>(null)

  const eligibleQuery = useQuery({
    queryKey: ['certificates', 'eligible'],
    queryFn: getEligibleInterns,
  })

  const certificatesQuery = useQuery({
    queryKey: ['certificates', 'company'],
    queryFn: getCompanyCertificates,
  })

  const issueMutation = useMutation({
    mutationFn: issueCertificate,
    onSuccess: async () => {
      setError(null)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['certificates', 'eligible'] }),
        queryClient.invalidateQueries({ queryKey: ['certificates', 'company'] }),
      ])
    },
    onError: (mutationError: Error) => setError(mutationError.message),
  })

  const handleDownload = async (url: string) => {
    setError(null)
    try {
      await downloadCertificate(url)
    } catch (downloadError) {
      setError(downloadError instanceof Error ? downloadError.message : 'Unable to download certificate.')
    }
  }

  const interns = eligibleQuery.data ?? []
  const certificates = certificatesQuery.data ?? []

  return (
    <PortalShell
      title="Certificates"
      description="Issue completion certificates after the coordinator signs off the completion checklist and the intern reaches the required OJT hours."
    >
      <div className="space-y-5">
        {error ? <Alert tone="error">{error}</Alert> : null}
        {eligibleQuery.isError ? <Alert tone="error">Unable to load eligible interns.</Alert> : null}

        <div>
          <h2 className="text-sm font-bold uppercase tracking-wide text-slate-500">
            Accepted interns
          </h2>
          {eligibleQuery.isPending ? (
            <div className="mt-3 flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
              <Spinner />
              Loading interns…
            </div>
          ) : null}
          {!eligibleQuery.isPending && interns.length === 0 ? (
            <div className="mt-3">
              <EmptyState
                icon={Award}
                title="No accepted interns"
                description="Accepted applicants who complete their hours will appear here."
              />
            </div>
          ) : null}

          <div className="mt-3 grid gap-4">
            {interns.map((intern) => (
              <Card key={intern.applicationId}>
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h3 className="text-base font-bold text-slate-900">{intern.studentName}</h3>
                    <p className="mt-0.5 text-xs text-slate-500">{intern.studentNumber}</p>
                  </div>
                  {intern.issued ? (
                    <Badge tone="success">issued</Badge>
                  ) : intern.eligible ? (
                    <Badge tone="warning">ready to issue</Badge>
                  ) : (
                    <Badge tone="neutral">in progress</Badge>
                  )}
                </div>

                  <div className="mt-4">
                    <div className="flex items-center justify-between text-xs text-slate-500">
                      <span>
                        {intern.completedHours} / {intern.requiredHours} hours
                      </span>
                      <span className="font-semibold text-slate-700">{intern.progressPercent}%</span>
                    </div>
                    <div className="mt-2 h-2 overflow-hidden rounded-full bg-slate-100">
                      <div
                        className="h-full rounded-full bg-brand-700"
                        style={{ width: `${Math.min(100, intern.progressPercent)}%` }}
                      />
                    </div>
                    <p className="mt-2 text-xs text-slate-500">
                      Completion checklist:{' '}
                      {intern.completionSignedOff ? 'signed off' : 'awaiting coordinator sign-off'}
                    </p>
                  </div>

                <div className="mt-4 flex flex-wrap justify-end gap-2">
                  {intern.issued ? (
                    <Button
                      variant="secondary"
                      className="px-3 py-2 text-xs"
                      onClick={() => {
                        const certificate = certificates.find(
                          (item) => item.applicationId === intern.applicationId,
                        )
                        if (certificate) handleDownload(certificate.downloadUrl)
                      }}
                    >
                      <Download className="size-3.5" aria-hidden="true" />
                      Download certificate
                    </Button>
                  ) : (
                    <Button
                      className="px-3 py-2 text-xs"
                      disabled={!intern.eligible || issueMutation.isPending}
                      onClick={() => issueMutation.mutate(intern.applicationId)}
                    >
                      <CheckCircle2 className="size-3.5" aria-hidden="true" />
                      {intern.eligible
                        ? 'Issue certificate'
                        : intern.completionSignedOff
                          ? 'Hours incomplete'
                          : 'Completion pending'}
                    </Button>
                  )}
                </div>
              </Card>
            ))}
          </div>
        </div>

        <div>
          <h2 className="text-sm font-bold uppercase tracking-wide text-slate-500">
            Issued certificates
          </h2>
          {certificatesQuery.isPending ? (
            <div className="mt-3 flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
              <Spinner />
              Loading certificates…
            </div>
          ) : null}
          {!certificatesQuery.isPending && certificates.length === 0 ? (
            <p className="mt-3 text-sm text-slate-500">No certificates issued yet.</p>
          ) : null}
          <div className="mt-3 grid gap-4">
            {certificates.map((certificate) => (
              <CertificateCard
                key={certificate.id}
                certificate={certificate}
                onDownload={handleDownload}
              />
            ))}
          </div>
        </div>

        {certificates.length > 0 ? (
          <p className="text-xs text-slate-400">
            Latest certificate issued {formatDate(certificates[0].issuedAt)}.
          </p>
        ) : null}
      </div>
    </PortalShell>
  )
}
