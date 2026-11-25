import { Download, FileText, Upload } from 'lucide-react'
import { useId } from 'react'

import type { DocumentView } from '@/features/documents/types'
import { DocumentStatusBadge } from '@/features/documents/components/DocumentStatusBadge'
import { formatBytes, formatDate } from '@/shared/lib/format'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'

interface DocumentCardProps {
  document: DocumentView
  isUploading: boolean
  onUpload: (file: File) => void
  onDownload: (url: string) => void
}

export function DocumentCard({ document, isUploading, onUpload, onDownload }: DocumentCardProps) {
  const inputId = useId()

  return (
    <article className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="flex min-w-0 items-start gap-3">
          <span className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-brand-800">
            <FileText className="size-5" aria-hidden="true" />
          </span>
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <h3 className="text-sm font-bold text-slate-900">{document.name}</h3>
              {document.required ? <Badge tone="brand">required</Badge> : null}
            </div>
            {document.description ? (
              <p className="mt-1 text-xs leading-relaxed text-slate-500">{document.description}</p>
            ) : null}
          </div>
        </div>
        <DocumentStatusBadge status={document.status} />
      </div>

      <dl className="mt-4 grid gap-2 border-t border-slate-100 pt-4 text-xs sm:grid-cols-3">
        <div>
          <dt className="text-slate-400">File</dt>
          <dd className="mt-0.5 truncate font-medium text-slate-700">
            {document.originalName ?? 'Not uploaded'}
          </dd>
        </div>
        <div>
          <dt className="text-slate-400">Size</dt>
          <dd className="mt-0.5 font-medium text-slate-700">{formatBytes(document.sizeBytes)}</dd>
        </div>
        <div>
          <dt className="text-slate-400">Updated</dt>
          <dd className="mt-0.5 font-medium text-slate-700">{formatDate(document.uploadedAt)}</dd>
        </div>
      </dl>

      {document.status === 'REJECTED' && document.remarks ? (
        <p className="mt-4 rounded-lg bg-red-50 px-3 py-2 text-xs leading-relaxed text-red-800">
          <span className="font-semibold">Reviewer note:</span> {document.remarks}
        </p>
      ) : null}

      <div className="mt-4 flex flex-wrap items-center gap-2">
        {document.uploaded && document.downloadUrl ? (
          <Button
            variant="secondary"
            className="px-3 py-2 text-xs"
            onClick={() => onDownload(document.downloadUrl as string)}
          >
            <Download className="size-3.5" aria-hidden="true" />
            Download
          </Button>
        ) : null}

        <label
          htmlFor={inputId}
          className="inline-flex cursor-pointer items-center justify-center gap-2 rounded-lg bg-brand-800 px-3 py-2 text-xs font-semibold text-white transition-colors hover:bg-brand-700 aria-disabled:cursor-not-allowed aria-disabled:bg-brand-300"
          aria-disabled={isUploading}
        >
          <Upload className="size-3.5" aria-hidden="true" />
          {isUploading ? 'Uploading…' : document.uploaded ? 'Replace file' : 'Upload file'}
        </label>
        <input
          id={inputId}
          type="file"
          accept=".pdf,.png,.jpg,.jpeg,application/pdf,image/png,image/jpeg"
          className="sr-only"
          disabled={isUploading}
          onChange={(event) => {
            const file = event.target.files?.[0]
            if (file) onUpload(file)
            event.target.value = ''
          }}
        />
        <span className="text-[11px] text-slate-400">PDF, PNG, or JPEG · max 10 MB</span>
      </div>
    </article>
  )
}
