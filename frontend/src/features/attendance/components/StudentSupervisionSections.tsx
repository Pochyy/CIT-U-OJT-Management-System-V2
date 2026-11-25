import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarDays, FileText, NotebookPen } from 'lucide-react'
import { useState } from 'react'

import {
  cancelLeaveRequest,
  createLeaveRequest,
  getMyJournals,
  getMyLeaveRequests,
  getMyTimesheets,
  submitJournal,
  submitTimesheet,
  type LeaveType,
} from '@/features/attendance/supervision-api'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Input } from '@/shared/ui/Input'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'
import { Textarea } from '@/shared/ui/Textarea'

function lastWeekStart(): string {
  const date = new Date()
  date.setDate(date.getDate() - 7)
  const offset = (date.getDay() + 6) % 7
  date.setDate(date.getDate() - offset)
  return date.toISOString().slice(0, 10)
}

function statusTone(status: string): 'success' | 'warning' | 'danger' | 'neutral' {
  if (status === 'APPROVED' || status === 'REVIEWED') return 'success'
  if (status === 'PENDING' || status === 'SUBMITTED') return 'warning'
  if (status === 'REJECTED') return 'danger'
  return 'neutral'
}

export function StudentSupervisionSections() {
  const queryClient = useQueryClient()
  const [leaveStart, setLeaveStart] = useState('')
  const [leaveEnd, setLeaveEnd] = useState('')
  const [leaveType, setLeaveType] = useState<LeaveType>('SICK')
  const [leaveReason, setLeaveReason] = useState('')
  const [leaveMessage, setLeaveMessage] = useState<string | null>(null)
  const [leaveError, setLeaveError] = useState<string | null>(null)
  const [weekStart, setWeekStart] = useState(lastWeekStart)
  const [timesheetMessage, setTimesheetMessage] = useState<string | null>(null)
  const [timesheetError, setTimesheetError] = useState<string | null>(null)
  const [journalWeek, setJournalWeek] = useState(lastWeekStart)
  const [journalSummary, setJournalSummary] = useState('')
  const [journalMessage, setJournalMessage] = useState<string | null>(null)
  const [journalError, setJournalError] = useState<string | null>(null)

  const leaveQuery = useQuery({ queryKey: ['leave', 'student'], queryFn: getMyLeaveRequests })
  const timesheetQuery = useQuery({ queryKey: ['timesheets', 'student'], queryFn: getMyTimesheets })
  const journalQuery = useQuery({ queryKey: ['journals', 'student'], queryFn: getMyJournals })

  const createLeave = useMutation({
    mutationFn: () =>
      createLeaveRequest({
        startDate: leaveStart,
        endDate: leaveEnd,
        leaveType,
        reason: leaveReason,
      }),
    onSuccess: async () => {
      setLeaveMessage('Leave request submitted.')
      setLeaveError(null)
      setLeaveReason('')
      await queryClient.invalidateQueries({ queryKey: ['leave', 'student'] })
    },
    onError: (error: Error) => {
      setLeaveMessage(null)
      setLeaveError(error.message)
    },
  })

  const cancelLeave = useMutation({
    mutationFn: cancelLeaveRequest,
    onSuccess: async () => {
      setLeaveMessage('Leave request cancelled.')
      setLeaveError(null)
      await queryClient.invalidateQueries({ queryKey: ['leave', 'student'] })
    },
    onError: (error: Error) => {
      setLeaveMessage(null)
      setLeaveError(error.message)
    },
  })

  const createTimesheet = useMutation({
    mutationFn: () => submitTimesheet(weekStart),
    onSuccess: async () => {
      setTimesheetMessage('Timesheet submitted for approval.')
      setTimesheetError(null)
      await queryClient.invalidateQueries({ queryKey: ['timesheets', 'student'] })
    },
    onError: (error: Error) => {
      setTimesheetMessage(null)
      setTimesheetError(error.message)
    },
  })

  const createJournal = useMutation({
    mutationFn: () => submitJournal(journalWeek, journalSummary),
    onSuccess: async () => {
      setJournalMessage('Weekly journal submitted.')
      setJournalError(null)
      setJournalSummary('')
      await queryClient.invalidateQueries({ queryKey: ['journals', 'student'] })
    },
    onError: (error: Error) => {
      setJournalMessage(null)
      setJournalError(error.message)
    },
  })

  return (
    <div className="grid gap-5 lg:grid-cols-2">
      <Card>
        <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
          <CalendarDays className="size-5 text-brand-700" aria-hidden="true" />
          Leave requests
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Approved leave is excluded from derived absences.
        </p>
        {leaveMessage ? <Alert tone="success" className="mt-3">{leaveMessage}</Alert> : null}
        {leaveError ? <Alert tone="error" className="mt-3">{leaveError}</Alert> : null}
        <form
          className="mt-4 space-y-3"
          onSubmit={(event) => {
            event.preventDefault()
            createLeave.mutate()
          }}
        >
          <div className="grid gap-3 sm:grid-cols-2">
            <Input
              label="Start date"
              type="date"
              value={leaveStart}
              onChange={(event) => setLeaveStart(event.target.value)}
              required
            />
            <Input
              label="End date"
              type="date"
              value={leaveEnd}
              onChange={(event) => setLeaveEnd(event.target.value)}
              required
            />
          </div>
          <Select
            label="Leave type"
            value={leaveType}
            onChange={(event) => setLeaveType(event.target.value as LeaveType)}
          >
            <option value="SICK">Sick</option>
            <option value="VACATION">Vacation</option>
            <option value="EMERGENCY">Emergency</option>
            <option value="OTHER">Other</option>
          </Select>
          <Textarea
            label="Reason"
            value={leaveReason}
            onChange={(event) => setLeaveReason(event.target.value)}
            required
          />
          <Button type="submit" disabled={createLeave.isPending}>
            {createLeave.isPending ? 'Submitting…' : 'Submit leave request'}
          </Button>
        </form>
        <div className="mt-4 space-y-2">
          {leaveQuery.isPending ? <Spinner /> : null}
          {leaveQuery.data?.map((leave) => (
            <div key={leave.id} className="rounded-lg border border-slate-200 p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-sm font-semibold text-slate-800">
                  {leave.leaveType} · {formatDate(leave.startDate)} – {formatDate(leave.endDate)}
                </p>
                <Badge tone={statusTone(leave.status)}>{leave.status}</Badge>
              </div>
              <p className="mt-1 text-xs text-slate-500">{leave.reason}</p>
              {leave.reviewNotes ? (
                <p className="mt-1 text-xs text-slate-500">Review: {leave.reviewNotes}</p>
              ) : null}
              {leave.status === 'PENDING' ? (
                <Button
                  variant="secondary"
                  className="mt-2 px-2.5 py-1.5 text-xs"
                  onClick={() => cancelLeave.mutate(leave.id)}
                  disabled={cancelLeave.isPending}
                >
                  Cancel
                </Button>
              ) : null}
            </div>
          ))}
        </div>
      </Card>

      <Card>
        <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
          <FileText className="size-5 text-brand-700" aria-hidden="true" />
          Weekly timesheets
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Submit a completed week for company approval. Approved weeks are locked.
        </p>
        {timesheetMessage ? <Alert tone="success" className="mt-3">{timesheetMessage}</Alert> : null}
        {timesheetError ? <Alert tone="error" className="mt-3">{timesheetError}</Alert> : null}
        <form
          className="mt-4 flex flex-wrap items-end gap-3"
          onSubmit={(event) => {
            event.preventDefault()
            createTimesheet.mutate()
          }}
        >
          <Input
            label="Week start (Monday)"
            type="date"
            value={weekStart}
            onChange={(event) => setWeekStart(event.target.value)}
          />
          <Button type="submit" disabled={createTimesheet.isPending}>
            {createTimesheet.isPending ? 'Submitting…' : 'Submit week'}
          </Button>
        </form>
        <div className="mt-4 space-y-2">
          {timesheetQuery.isPending ? <Spinner /> : null}
          {timesheetQuery.data?.map((timesheet) => (
            <div key={timesheet.id} className="rounded-lg border border-slate-200 p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-sm font-semibold text-slate-800">
                  {formatDate(timesheet.weekStart)} – {formatDate(timesheet.weekEnd)}
                </p>
                <Badge tone={statusTone(timesheet.status)}>{timesheet.status}</Badge>
              </div>
              <p className="mt-1 text-xs text-slate-500">
                {(timesheet.totalMinutes / 60).toFixed(1)} hours
                {timesheet.reviewNotes ? ` · ${timesheet.reviewNotes}` : ''}
              </p>
            </div>
          ))}
        </div>
      </Card>

      <Card className="lg:col-span-2">
        <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
          <NotebookPen className="size-5 text-brand-700" aria-hidden="true" />
          Weekly journals
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Record what you accomplished and what you learned each week.
        </p>
        {journalMessage ? <Alert tone="success" className="mt-3">{journalMessage}</Alert> : null}
        {journalError ? <Alert tone="error" className="mt-3">{journalError}</Alert> : null}
        <form
          className="mt-4 space-y-3"
          onSubmit={(event) => {
            event.preventDefault()
            createJournal.mutate()
          }}
        >
          <Input
            label="Week start (Monday)"
            type="date"
            value={journalWeek}
            onChange={(event) => setJournalWeek(event.target.value)}
          />
          <Textarea
            label="Weekly summary"
            value={journalSummary}
            onChange={(event) => setJournalSummary(event.target.value)}
            placeholder="Tasks completed, skills practiced, challenges, and next steps…"
            required
          />
          <Button type="submit" disabled={createJournal.isPending}>
            {createJournal.isPending ? 'Submitting…' : 'Submit journal'}
          </Button>
        </form>
        <div className="mt-4 grid gap-2 sm:grid-cols-2">
          {journalQuery.data?.map((journal) => (
            <div key={journal.id} className="rounded-lg border border-slate-200 p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-sm font-semibold text-slate-800">
                  {formatDate(journal.weekStart)} – {formatDate(journal.weekEnd)}
                </p>
                <Badge tone={statusTone(journal.status)}>{journal.status}</Badge>
              </div>
              <p className="mt-1 line-clamp-4 text-xs text-slate-500">{journal.summary}</p>
              {journal.reviewNotes ? (
                <p className="mt-1 text-xs text-slate-500">Review: {journal.reviewNotes}</p>
              ) : null}
            </div>
          ))}
        </div>
      </Card>
    </div>
  )
}
