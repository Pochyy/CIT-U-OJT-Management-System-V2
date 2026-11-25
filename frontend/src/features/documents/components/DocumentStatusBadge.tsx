import { Badge } from '@/shared/ui/Badge'
import type { DocumentStatus } from '@/features/documents/types'

const TONES: Record<DocumentStatus, 'warning' | 'success' | 'danger'> = {
  PENDING: 'warning',
  VERIFIED: 'success',
  REJECTED: 'danger',
}

export function DocumentStatusBadge({ status }: { status: DocumentStatus }) {
  return <Badge tone={TONES[status]}>{status.toLowerCase()}</Badge>
}
