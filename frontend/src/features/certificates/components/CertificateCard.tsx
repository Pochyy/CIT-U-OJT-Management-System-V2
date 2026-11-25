import { Download } from 'lucide-react'

import type { Certificate } from '@/features/certificates/types'
import { formatDate } from '@/shared/lib/format'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'

export function CertificateCard({
  certificate,
  onDownload,
}: {
  certificate: Certificate
  onDownload: (url: string) => void
}) {
  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-base font-bold text-slate-900">{certificate.studentName}</h2>
          <p className="mt-0.5 text-sm text-slate-500">
            {certificate.positionTitle} · {certificate.companyName}
          </p>
          {certificate.revoked ? (
            <Badge tone="danger" className="mt-2">
              Revoked{certificate.revocationReason ? `: ${certificate.revocationReason}` : ''}
            </Badge>
          ) : null}
        </div>
        {!certificate.revoked ? (
          <Button
            variant="secondary"
            className="px-3 py-2 text-xs"
            onClick={() => onDownload(certificate.downloadUrl)}
          >
            <Download className="size-3.5" aria-hidden="true" />
            Download PDF
          </Button>
        ) : null}
      </div>

      <dl className="mt-4 grid gap-3 border-t border-slate-100 pt-4 text-xs sm:grid-cols-2">
        <div>
          <dt className="text-slate-400">Serial</dt>
          <dd className="mt-0.5 font-mono text-slate-700">{certificate.serial}</dd>
        </div>
        <div>
          <dt className="text-slate-400">Verification code</dt>
          <dd className="mt-0.5 font-mono text-slate-700">{certificate.verificationCode}</dd>
        </div>
        <div>
          <dt className="text-slate-400">Hours</dt>
          <dd className="mt-0.5 font-medium text-slate-700">
            {certificate.completedHours} / {certificate.requiredHours} h
          </dd>
        </div>
        <div>
          <dt className="text-slate-400">Issued</dt>
          <dd className="mt-0.5 font-medium text-slate-700">{formatDate(certificate.issuedAt)}</dd>
        </div>
      </dl>
    </Card>
  )
}
