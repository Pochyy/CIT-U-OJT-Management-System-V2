export type DocumentStatus = 'PENDING' | 'VERIFIED' | 'REJECTED'
export type DocumentOwnerType = 'STUDENT' | 'COMPANY'

export interface DocumentView {
  id: number | null
  typeCode: string
  name: string
  description: string | null
  required: boolean
  status: DocumentStatus
  uploaded: boolean
  originalName: string | null
  mimeType: string | null
  sizeBytes: number | null
  uploadedAt: string | null
  reviewedAt: string | null
  remarks: string | null
  downloadUrl: string | null
}

export interface DocumentQueueItem {
  id: number
  ownerType: DocumentOwnerType
  ownerId: number
  ownerName: string
  ownerReference: string
  documentType: string
  originalName: string
  status: DocumentStatus
  uploadedAt: string | null
  reviewedAt: string | null
  reviewedBy: string | null
  remarks: string | null
  sizeBytes: number | null
  downloadUrl: string
}

export interface ReviewDocumentInput {
  status: 'VERIFIED' | 'REJECTED'
  remarks?: string
}

export interface CoordinatorInvite {
  id: number
  email: string
  status: 'PENDING' | 'USED' | 'EXPIRED'
  expiresAt: string
  usedAt: string | null
  createdAt: string
}

export interface CreatedInvite {
  email: string
  token: string
  expiresAt: string
}
