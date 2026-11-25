import { useQuery } from '@tanstack/react-query'
import { Award } from 'lucide-react'
import { useState } from 'react'

import { downloadCertificate, getStudentCertificates } from '@/features/certificates/api'
import { CertificateCard } from '@/features/certificates/components/CertificateCard'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { Alert } from '@/shared/ui/Alert'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function StudentCertificatesPage() {
  const [error, setError] = useState<string | null>(null)

  const certificatesQuery = useQuery({
    queryKey: ['certificates', 'student'],
    queryFn: getStudentCertificates,
  })

  const handleDownload = async (url: string) => {
    setError(null)
    try {
      await downloadCertificate(url)
    } catch (downloadError) {
      setError(downloadError instanceof Error ? downloadError.message : 'Unable to download certificate.')
    }
  }

  const certificates = certificatesQuery.data ?? []

  return (
    <PortalShell
      title="Certificates"
      description="Your issued OJT completion certificates. Each certificate has a serial and a public verification code."
    >
      <div className="space-y-4">
        {error ? <Alert tone="error">{error}</Alert> : null}
        {certificatesQuery.isError ? (
          <Alert tone="error">Unable to load your certificates.</Alert>
        ) : null}

        {certificatesQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading certificates…
          </div>
        ) : null}

        {!certificatesQuery.isPending && !certificatesQuery.isError && certificates.length === 0 ? (
          <EmptyState
            icon={Award}
            title="No certificates yet"
            description="Your coordinator can issue a certificate after the completion checklist is signed off and your OJT hours are complete."
          />
        ) : null}

        <div className="grid gap-4">
          {certificates.map((certificate) => (
            <CertificateCard
              key={certificate.id}
              certificate={certificate}
              onDownload={handleDownload}
            />
          ))}
        </div>
      </div>
    </PortalShell>
  )
}
