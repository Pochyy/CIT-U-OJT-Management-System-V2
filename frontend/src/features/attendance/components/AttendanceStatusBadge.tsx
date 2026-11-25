import type { AttendanceStatus } from '@/features/attendance/types'
import { Badge } from '@/shared/ui/Badge'

const TONES: Record<AttendanceStatus, 'success' | 'warning' | 'danger' | 'neutral'> = {
  PRESENT: 'success',
  LATE: 'warning',
  ABSENT: 'danger',
  LEAVE: 'neutral',
  HALF_DAY: 'warning',
  NOT_STARTED: 'neutral',
  HOLIDAY: 'neutral',
}

export function AttendanceStatusBadge({ status }: { status: AttendanceStatus }) {
  return <Badge tone={TONES[status]}>{status.toLowerCase().replaceAll('_', ' ')}</Badge>
}
