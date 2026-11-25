import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ClipboardCheck } from 'lucide-react'
import { useState } from 'react'

import { downloadDocument, getMyDocuments, uploadDocument } from '@/features/documents/api'
import { DocumentCard } from '@/features/documents/components/DocumentCard'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { Alert } from '@/shared/ui/Alert'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

interface MyDocumentsPageProps {
  portal: 'student' | 'company'
  title: string
  description: string
}

export function MyDocumentsPage({ portal, title, description }: MyDocumentsPageProps) {
  const queryClient = useQueryClient()
  const [actionError, setActionError] = useState<string | null>(null)

  const documentsQuery = useQuery({
    queryKey: ['documents', portal],
    queryFn: () => getMyDocuments(portal),
  })

  const uploadMutation = useMutation({
    mutationFn: ({ typeCode, file }: { typeCode: string; file: File }) =>
      uploadDocument(portal, typeCode, file),
    onSuccess: async () => {
      setActionError(null)
      await queryClient.invalidateQueries({ queryKey: ['documents', portal] })
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const documents = documentsQuery.data ?? []
  const uploaded = documents.filter((item) => item.uploaded).length
  const verified = documents.filter((item) => item.status === 'VERIFIED').length

  const handleDownload = async (url: string) => {
    setActionError(null)
    try {
      await downloadDocument(url)
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'Unable to download this file.')
    }
  }

  return (
    <PortalShell title={title} description={description}>
      <div className="space-y-5">
        <div className="grid gap-4 sm:grid-cols-3">
          <Card className="p-5">
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">Required</p>
            <p className="mt-2 text-2xl font-bold text-slate-900">{documents.length}</p>
          </Card>
          <Card className="p-5">
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">Uploaded</p>
            <p className="mt-2 text-2xl font-bold text-slate-900">{uploaded}</p>
          </Card>
          <Card className="p-5">
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">Verified</p>
            <p className="mt-2 text-2xl font-bold text-emerald-700">{verified}</p>
          </Card>
        </div>

        {actionError ? <Alert tone="error">{actionError}</Alert> : null}
        {documentsQuery.isError ? (
          <Alert tone="error">
            {documentsQuery.error instanceof Error
              ? documentsQuery.error.message
              : 'Unable to load your documents.'}
          </Alert>
        ) : null}

        {documentsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading your requirements…
          </div>
        ) : null}

        {!documentsQuery.isPending && !documentsQuery.isError && documents.length === 0 ? (
          <EmptyState
            icon={ClipboardCheck}
            title="No requirements configured"
            description="No active document requirements are configured for this portal yet."
          />
        ) : null}

        {documents.length > 0 ? (
          <div className="grid gap-4">
            {documents.map((document) => (
              <DocumentCard
                key={document.typeCode}
                document={document}
                isUploading={
                  uploadMutation.isPending && uploadMutation.variables?.typeCode === document.typeCode
                }
                onUpload={(file) => uploadMutation.mutate({ typeCode: document.typeCode, file })}
                onDownload={handleDownload}
              />
            ))}
          </div>
        ) : null}
      </div>
    </PortalShell>
  )
}
