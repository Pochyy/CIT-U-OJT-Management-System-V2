import { Badge } from '@/shared/ui/Badge'

export function VerificationBadge({ status }: { status: string }) {
  const tone = status === 'VERIFIED' ? 'success' : status === 'REJECTED' ? 'danger' : 'warning'
  return <Badge tone={tone}>{status}</Badge>
}

export function AccountStatusBadge({ status }: { status: string }) {
  const tone = status === 'ACTIVE' ? 'success' : status === 'SUSPENDED' ? 'danger' : 'neutral'
  return <Badge tone={tone}>{status.replaceAll('_', ' ')}</Badge>
}
