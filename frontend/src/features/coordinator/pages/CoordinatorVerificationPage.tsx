import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CheckCircle2, Download, Inbox, XCircle } from 'lucide-react'
import { useState } from 'react'

import {
  downloadDocument,
  getDocumentQueue,
  reviewDocument,
} from '@/features/documents/api'
import { DocumentStatusBadge } from '@/features/documents/components/DocumentStatusBadge'
import type {
  DocumentOwnerType,
  DocumentQueueItem,
  DocumentStatus,
} from '@/features/documents/types'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatBytes, formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

type StatusFilter = DocumentStatus | 'ALL'
type OwnerFilter = DocumentOwnerType | 'ALL'

export function CoordinatorVerificationPage() {
  const queryClient = useQueryClient()
  const [status, setStatus] = useState<StatusFilter>('PENDING')
  const [ownerType, setOwnerType] = useState<OwnerFilter>('ALL')
  const [reviewTarget, setReviewTarget] = useState<DocumentQueueItem | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const queueQuery = useQuery({
    queryKey: ['documents', 'queue', status, ownerType],
    queryFn: () => getDocumentQueue({ status, ownerType }),
  })

  const reviewMutation = useMutation({
    mutationFn: ({
      documentId,
      decision,
      remarks,
    }: {
      documentId: number
      decision: 'VERIFIED' | 'REJECTED'
      remarks: string
    }) => reviewDocument(documentId, { status: decision, remarks }),
    onSuccess: async () => {
      setReviewTarget(null)
      await queryClient.invalidateQueries({ queryKey: ['documents', 'queue'] })
    },
  })

  const handleDownload = async (url: string) => {
    setActionError(null)
    try {
      await downloadDocument(url)
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'Unable to download this file.')
    }
  }

  const documents = queueQuery.data ?? []

  return (
    <PortalShell
      title="Verification queue"
      description="Review uploaded student and company documents. Every decision is audited and updates the owner's verification status."
    >
      <div className="space-y-5">
        <Card className="p-4">
          <div className="flex flex-wrap items-end gap-4">
            <label className="space-y-1 text-xs font-semibold text-slate-500">
              Status
              <select
                value={status}
                onChange={(event) => setStatus(event.target.value as StatusFilter)}
                className="block min-w-40 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-800"
              >
                <option value="PENDING">Pending</option>
                <option value="VERIFIED">Verified</option>
                <option value="REJECTED">Rejected</option>
                <option value="ALL">All statuses</option>
              </select>
            </label>

            <label className="space-y-1 text-xs font-semibold text-slate-500">
              Owner
              <select
                value={ownerType}
                onChange={(event) => setOwnerType(event.target.value as OwnerFilter)}
                className="block min-w-40 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-800"
              >
                <option value="ALL">Students and companies</option>
                <option value="STUDENT">Students</option>
                <option value="COMPANY">Companies</option>
              </select>
            </label>

            <span className="ml-auto text-xs text-slate-500">
              {documents.length} document{documents.length === 1 ? '' : 's'}
            </span>
          </div>
        </Card>

        {actionError ? <Alert tone="error">{actionError}</Alert> : null}
        {queueQuery.isError ? (
          <Alert tone="error">
            {queueQuery.error instanceof Error
              ? queueQuery.error.message
              : 'Unable to load the verification queue.'}
          </Alert>
        ) : null}

        {queueQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading the queue…
          </div>
        ) : null}

        {!queueQuery.isPending && !queueQuery.isError && documents.length === 0 ? (
          <EmptyState
            icon={Inbox}
            title="Nothing to review"
            description={
              status === 'PENDING'
                ? 'No pending documents match this filter right now.'
                : 'No documents match the selected filters.'
            }
          />
        ) : null}

        {documents.length > 0 ? (
          <Card className="overflow-hidden p-0">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[860px] border-collapse text-left text-sm">
                <thead className="bg-slate-50 text-[11px] uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3 font-semibold">Owner</th>
                    <th className="px-4 py-3 font-semibold">Document</th>
                    <th className="px-4 py-3 font-semibold">Uploaded</th>
                    <th className="px-4 py-3 font-semibold">Status</th>
                    <th className="px-4 py-3 font-semibold">Reviewer</th>
                    <th className="px-4 py-3 text-right font-semibold">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {documents.map((document) => (
                    <tr key={document.id} className="align-top">
                      <td className="px-4 py-4">
                        <p className="font-semibold text-slate-900">{document.ownerName}</p>
                        <p className="mt-0.5 text-xs text-slate-500">
                          {document.ownerType.toLowerCase()} · {document.ownerReference}
                        </p>
                      </td>
                      <td className="px-4 py-4">
                        <p className="font-medium text-slate-800">{document.documentType}</p>
                        <p className="mt-0.5 text-xs text-slate-500">
                          {document.originalName} · {formatBytes(document.sizeBytes)}
                        </p>
                      </td>
                      <td className="px-4 py-4 text-xs text-slate-600">
                        {formatDate(document.uploadedAt)}
                      </td>
                      <td className="px-4 py-4">
                        <DocumentStatusBadge status={document.status} />
                      </td>
                      <td className="px-4 py-4 text-xs text-slate-600">
                        {document.reviewedBy ?? '—'}
                        {document.reviewedAt ? (
                          <span className="block text-slate-400">{formatDate(document.reviewedAt)}</span>
                        ) : null}
                      </td>
                      <td className="px-4 py-4">
                        <div className="flex justify-end gap-2">
                          <Button
                            variant="secondary"
                            className="px-2.5 py-1.5 text-xs"
                            onClick={() => handleDownload(document.downloadUrl)}
                          >
                            <Download className="size-3.5" aria-hidden="true" />
                            File
                          </Button>
                          <Button
                            variant="secondary"
                            className="px-2.5 py-1.5 text-xs"
                            onClick={() => setReviewTarget(document)}
                          >
                            Review
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
        ) : null}
      </div>

      {reviewTarget ? (
        <ReviewDialog
          key={reviewTarget.id}
          document={reviewTarget}
          isSubmitting={reviewMutation.isPending}
          error={reviewMutation.error instanceof Error ? reviewMutation.error.message : null}
          onClose={() => {
            reviewMutation.reset()
            setReviewTarget(null)
          }}
          onSubmit={(decision, remarks) =>
            reviewMutation.mutate({ documentId: reviewTarget.id, decision, remarks })
          }
        />
      ) : null}
    </PortalShell>
  )
}

function ReviewDialog({
  document,
  isSubmitting,
  error,
  onClose,
  onSubmit,
}: {
  document: DocumentQueueItem
  isSubmitting: boolean
  error: string | null
  onClose: () => void
  onSubmit: (decision: 'VERIFIED' | 'REJECTED', remarks: string) => void
}) {
  const [remarks, setRemarks] = useState(document.remarks ?? '')

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4"
      role="presentation"
      onClick={onClose}
    >
      <div
        className="w-full max-w-lg rounded-xl bg-white p-6 shadow-xl"
        role="dialog"
        aria-modal="true"
        aria-labelledby="review-title"
        onClick={(event) => event.stopPropagation()}
      >
        <h2 id="review-title" className="text-lg font-bold text-slate-900">
          Review document
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          {document.ownerName} · {document.documentType}
        </p>

        {error ? (
          <Alert tone="error" className="mt-4">
            {error}
          </Alert>
        ) : null}

        <div className="mt-5">
          <label htmlFor="review-remarks" className="text-sm font-semibold text-slate-700">
            Reviewer notes
          </label>
          <textarea
            id="review-remarks"
            value={remarks}
            onChange={(event) => setRemarks(event.target.value)}
            rows={4}
            maxLength={1000}
            placeholder="Explain what was accepted or what the owner must fix."
            className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 shadow-sm focus:border-brand-600"
          />
        </div>

        <div className="mt-6 flex flex-wrap justify-end gap-2">
          <Button variant="secondary" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            variant="secondary"
            className="border-red-200 text-red-700 hover:bg-red-50"
            disabled={isSubmitting}
            onClick={() => onSubmit('REJECTED', remarks)}
          >
            <XCircle className="size-4" aria-hidden="true" />
            Reject
          </Button>
          <Button
            disabled={isSubmitting}
            onClick={() => onSubmit('VERIFIED', remarks)}
          >
            <CheckCircle2 className="size-4" aria-hidden="true" />
            {isSubmitting ? 'Saving…' : 'Approve'}
          </Button>
        </div>
      </div>
    </div>
  )
}
