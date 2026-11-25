import type { ApplicationStatus } from '@/features/applications/types'
import { Badge } from '@/shared/ui/Badge'

const TONES: Record<ApplicationStatus, 'neutral' | 'warning' | 'success' | 'danger'> = {
  SUBMITTED: 'neutral',
  SHORTLISTED: 'warning',
  ACCEPTED: 'success',
  REJECTED: 'danger',
  WITHDRAWN: 'neutral',
}

export function ApplicationStatusBadge({ status }: { status: ApplicationStatus }) {
  return <Badge tone={TONES[status]}>{status.toLowerCase()}</Badge>
}

export function InternshipStatusBadge({ status }: { status: 'DRAFT' | 'OPEN' | 'CLOSED' }) {
  const tone = status === 'OPEN' ? 'success' : status === 'DRAFT' ? 'warning' : 'neutral'
  return <Badge tone={tone}>{status.toLowerCase()}</Badge>
}
