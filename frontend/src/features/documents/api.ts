import { apiDownload, apiFetch, saveBlob } from '@/shared/lib/http'
import type {
  CoordinatorInvite,
  CreatedInvite,
  DocumentOwnerType,
  DocumentQueueItem,
  DocumentStatus,
  DocumentView,
  ReviewDocumentInput,
} from '@/features/documents/types'

type OwnerPortal = 'student' | 'company'

export function getMyDocuments(portal: OwnerPortal): Promise<DocumentView[]> {
  return apiFetch<DocumentView[]>(`/${portal}/documents`)
}

export function uploadDocument(
  portal: OwnerPortal,
  typeCode: string,
  file: File,
): Promise<DocumentView> {
  const form = new FormData()
  form.append('file', file)
  return apiFetch<DocumentView>(`/${portal}/documents/${typeCode}/upload`, {
    method: 'POST',
    body: form,
  })
}

export function getDocumentQueue(filters: {
  status?: DocumentStatus | 'ALL'
  ownerType?: DocumentOwnerType | 'ALL'
}): Promise<DocumentQueueItem[]> {
  const params = new URLSearchParams()
  if (filters.status && filters.status !== 'ALL') params.set('status', filters.status)
  if (filters.ownerType && filters.ownerType !== 'ALL') params.set('ownerType', filters.ownerType)
  const query = params.toString()
  return apiFetch<DocumentQueueItem[]>(`/coordinator/documents${query ? `?${query}` : ''}`)
}

export function reviewDocument(
  documentId: number,
  input: ReviewDocumentInput,
): Promise<DocumentQueueItem> {
  return apiFetch<DocumentQueueItem>(`/coordinator/documents/${documentId}/review`, {
    method: 'POST',
    body: input,
  })
}

export async function downloadDocument(downloadUrl: string): Promise<void> {
  const { blob, filename } = await apiDownload(downloadUrl)
  saveBlob(blob, filename)
}

export function getCoordinatorInvites(): Promise<CoordinatorInvite[]> {
  return apiFetch<CoordinatorInvite[]>('/coordinator/invites')
}

export function createCoordinatorInvite(email: string): Promise<CreatedInvite> {
  return apiFetch<CreatedInvite>('/coordinator/invites', {
    method: 'POST',
    body: { email },
  })
}
