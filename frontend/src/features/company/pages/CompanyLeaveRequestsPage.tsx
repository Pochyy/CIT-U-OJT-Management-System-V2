import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarDays } from 'lucide-react'
import { useState } from 'react'

import {
  getCompanyLeaveRequests,
  reviewCompanyLeave,
  type LeaveRequest,
} from '@/features/attendance/supervision-api'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Spinner } from '@/shared/ui/Spinner'

function statusTone(status: string): 'success' | 'warning' | 'danger' | 'neutral' {
  if (status === 'APPROVED') return 'success'
  if (status === 'PENDING') return 'warning'
  if (status === 'REJECTED') return 'danger'
  return 'neutral'
}

function LeaveReviewCard({ leave }: { leave: LeaveRequest }) {
  const queryClient = useQueryClient()
  const [notes, setNotes] = useState('')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const reviewMutation = useMutation({
    mutationFn: (status: 'APPROVED' | 'REJECTED') =>
      reviewCompanyLeave(leave.id, status, notes || undefined),
    onSuccess: async () => {
      setMessage('Leave request reviewed.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['company', 'leave'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="font-semibold text-slate-900">{leave.studentName}</p>
          <p className="mt-0.5 text-sm text-slate-500">
            {leave.studentNumber} · {leave.positionTitle}
          </p>
          <p className="mt-1 text-sm font-medium text-slate-700">
            {leave.leaveType} · {formatDate(leave.startDate)} – {formatDate(leave.endDate)}
          </p>
        </div>
        <Badge tone={statusTone(leave.status)}>{leave.status}</Badge>
      </div>
      <p className="mt-3 rounded-lg bg-slate-50 p-3 text-sm text-slate-600">{leave.reason}</p>
      {leave.reviewNotes ? (
        <p className="mt-2 text-xs text-slate-500">Review notes: {leave.reviewNotes}</p>
      ) : null}
      {message ? <Alert tone="success" className="mt-3">{message}</Alert> : null}
      {error ? <Alert tone="error" className="mt-3">{error}</Alert> : null}
      {leave.status === 'PENDING' ? (
        <div className="mt-4 space-y-3">
          <Input
            label="Review notes (optional)"
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
          />
          <div className="flex gap-2">
            <Button
              onClick={() => reviewMutation.mutate('APPROVED')}
              disabled={reviewMutation.isPending}
            >
              Approve
            </Button>
            <Button
              variant="secondary"
              onClick={() => reviewMutation.mutate('REJECTED')}
              disabled={reviewMutation.isPending}
            >
              Reject
            </Button>
          </div>
        </div>
      ) : null}
    </Card>
  )
}

export function CompanyLeaveRequestsPage() {
  const leaveQuery = useQuery({
    queryKey: ['company', 'leave'],
    queryFn: getCompanyLeaveRequests,
  })
  const requests = leaveQuery.data ?? []

  return (
    <PortalShell
      title="Leave requests"
      description="Review student leave requests for your OJT placements. Approved leave is excluded from absences."
    >
      <div className="space-y-4">
        {leaveQuery.isError ? <Alert tone="error">Unable to load leave requests.</Alert> : null}
        {leaveQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading leave requests…
          </div>
        ) : null}
        {!leaveQuery.isPending && !leaveQuery.isError && requests.length === 0 ? (
          <EmptyState
            icon={CalendarDays}
            title="No leave requests"
            description="Student leave requests will appear here for review."
          />
        ) : null}
        {requests.map((leave) => (
          <LeaveReviewCard key={leave.id} leave={leave} />
        ))}
      </div>
    </PortalShell>
  )
}
