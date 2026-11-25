import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Download, FileClock } from 'lucide-react'
import { useState } from 'react'

import { downloadCompanyDtr } from '@/features/attendance/api'
import {
  correctAttendance,
  getCompanyTimesheetDetail,
  getCompanyTimesheets,
  reviewCompanyTimesheet,
  type AttendanceSession,
  type Timesheet,
} from '@/features/attendance/supervision-api'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'

function statusTone(status: string): 'success' | 'warning' | 'danger' | 'neutral' {
  if (status === 'APPROVED') return 'success'
  if (status === 'SUBMITTED') return 'warning'
  if (status === 'REJECTED') return 'danger'
  return 'neutral'
}

function timeValue(value: string | null): string {
  return value ? value.slice(0, 5) : ''
}

function timePayload(value: string): string | null {
  if (!value) return null
  return value.length === 5 ? `${value}:00` : value
}

function SessionCorrectionRow({ session }: { session: AttendanceSession }) {
  const queryClient = useQueryClient()
  const [timeIn, setTimeIn] = useState(timeValue(session.timeIn))
  const [timeOut, setTimeOut] = useState(timeValue(session.timeOut))
  const [status, setStatus] = useState(session.status)
  const [remarks, setRemarks] = useState(session.remarks ?? '')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const mutation = useMutation({
    mutationFn: () =>
      correctAttendance(session.id, {
        timeIn: timePayload(timeIn),
        timeOut: timePayload(timeOut),
        status,
        remarks: remarks || undefined,
      }),
    onSuccess: async () => {
      setMessage('Attendance corrected.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['company', 'timesheet-detail'] })
      await queryClient.invalidateQueries({ queryKey: ['company', 'timesheets'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  return (
    <div className="rounded-lg border border-slate-200 p-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p className="text-sm font-semibold text-slate-800">{formatDate(session.workDate)}</p>
        <Badge tone={statusTone(session.status)}>{session.status}</Badge>
      </div>
      <div className="mt-3 grid gap-2 sm:grid-cols-4">
        <Input label="Time in" type="time" value={timeIn} onChange={(event) => setTimeIn(event.target.value)} />
        <Input label="Time out" type="time" value={timeOut} onChange={(event) => setTimeOut(event.target.value)} />
        <Select label="Status" value={status} onChange={(event) => setStatus(event.target.value)}>
          <option value="PRESENT">Present</option>
          <option value="LATE">Late</option>
          <option value="ABSENT">Absent</option>
          <option value="LEAVE">Leave</option>
          <option value="HALF_DAY">Half day</option>
        </Select>
        <Input label="Remarks" value={remarks} onChange={(event) => setRemarks(event.target.value)} />
      </div>
      {message ? <Alert tone="success" className="mt-2">{message}</Alert> : null}
      {error ? <Alert tone="error" className="mt-2">{error}</Alert> : null}
      <Button
        variant="secondary"
        className="mt-2 px-2.5 py-1.5 text-xs"
        onClick={() => mutation.mutate()}
        disabled={mutation.isPending}
      >
        Save correction
      </Button>
    </div>
  )
}

function TimesheetReviewPanel({ timesheet }: { timesheet: Timesheet }) {
  const queryClient = useQueryClient()
  const [notes, setNotes] = useState('')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [dtrError, setDtrError] = useState<string | null>(null)

  const detailQuery = useQuery({
    queryKey: ['company', 'timesheet-detail', timesheet.id],
    queryFn: () => getCompanyTimesheetDetail(timesheet.id),
  })

  const reviewMutation = useMutation({
    mutationFn: (status: 'APPROVED' | 'REJECTED') =>
      reviewCompanyTimesheet(timesheet.id, status, notes || undefined),
    onSuccess: async () => {
      setMessage('Timesheet reviewed.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['company', 'timesheets'] })
      await queryClient.invalidateQueries({ queryKey: ['company', 'timesheet-detail', timesheet.id] })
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
          <p className="font-semibold text-slate-900">{timesheet.studentName}</p>
          <p className="mt-0.5 text-sm text-slate-500">
            {timesheet.studentNumber} · {timesheet.positionTitle}
          </p>
          <p className="mt-1 text-xs text-slate-500">
            {formatDate(timesheet.weekStart)} – {formatDate(timesheet.weekEnd)} ·{' '}
            {(timesheet.totalMinutes / 60).toFixed(1)} hours
          </p>
        </div>
        <Badge tone={statusTone(timesheet.status)}>{timesheet.status}</Badge>
      </div>

      {message ? <Alert tone="success" className="mt-3">{message}</Alert> : null}
      {error ? <Alert tone="error" className="mt-3">{error}</Alert> : null}

      {timesheet.status !== 'APPROVED' ? (
        <div className="mt-4 space-y-3">
          <Input
            label="Review notes (optional)"
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
          />
          <div className="flex flex-wrap gap-2">
            <Button
              onClick={() => reviewMutation.mutate('APPROVED')}
              disabled={reviewMutation.isPending}
            >
              Approve week
            </Button>
            <Button
              variant="secondary"
              onClick={() => reviewMutation.mutate('REJECTED')}
              disabled={reviewMutation.isPending}
            >
              Reject
            </Button>
            <Button
              variant="secondary"
              onClick={async () => {
                setDtrError(null)
                try {
                  await downloadCompanyDtr(timesheet.applicationId)
                } catch (caught) {
                  setDtrError(caught instanceof Error ? caught.message : 'Unable to download DTR.')
                }
              }}
            >
              <Download className="size-4" aria-hidden="true" />
              DTR PDF
            </Button>
          </div>
          {dtrError ? <Alert tone="error">{dtrError}</Alert> : null}
        </div>
      ) : null}

      {detailQuery.isPending ? <Spinner className="mt-4" /> : null}
      {detailQuery.isError ? <Alert tone="error" className="mt-3">Unable to load week sessions.</Alert> : null}
      <div className="mt-4 space-y-2">
        {detailQuery.data?.sessions.map((session) => (
          <SessionCorrectionRow key={session.id} session={session} />
        ))}
      </div>
    </Card>
  )
}

export function CompanyTimesheetsPage() {
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const timesheetsQuery = useQuery({
    queryKey: ['company', 'timesheets'],
    queryFn: getCompanyTimesheets,
  })
  const timesheets = timesheetsQuery.data ?? []
  const selected = timesheets.find((timesheet) => timesheet.id === selectedId) ?? null

  return (
    <PortalShell
      title="Timesheets"
      description="Review weekly timesheets, approve completed weeks, and correct attendance before locking."
    >
      <div className="space-y-5">
        {timesheetsQuery.isError ? <Alert tone="error">Unable to load timesheets.</Alert> : null}
        {timesheetsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading timesheets…
          </div>
        ) : null}
        {!timesheetsQuery.isPending && !timesheetsQuery.isError && timesheets.length === 0 ? (
          <EmptyState
            icon={FileClock}
            title="No timesheets yet"
            description="Submitted student timesheets will appear here."
          />
        ) : null}

        {timesheets.length > 0 ? (
          <Card className="overflow-hidden p-0">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[720px] text-left text-sm">
                <thead className="bg-slate-50 text-[11px] uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3 font-semibold">Student</th>
                    <th className="px-4 py-3 font-semibold">Week</th>
                    <th className="px-4 py-3 font-semibold">Hours</th>
                    <th className="px-4 py-3 font-semibold">Status</th>
                    <th className="px-4 py-3 text-right font-semibold">Review</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {timesheets.map((timesheet) => (
                    <tr key={timesheet.id}>
                      <td className="px-4 py-3">
                        <p className="font-semibold text-slate-800">{timesheet.studentName}</p>
                        <p className="text-xs text-slate-500">{timesheet.studentNumber}</p>
                      </td>
                      <td className="px-4 py-3 text-slate-600">
                        {formatDate(timesheet.weekStart)} – {formatDate(timesheet.weekEnd)}
                      </td>
                      <td className="px-4 py-3 text-slate-600">
                        {(timesheet.totalMinutes / 60).toFixed(1)} h
                      </td>
                      <td className="px-4 py-3">
                        <Badge tone={statusTone(timesheet.status)}>{timesheet.status}</Badge>
                      </td>
                      <td className="px-4 py-3 text-right">
                        <Button
                          variant="secondary"
                          className="px-2.5 py-1.5 text-xs"
                          onClick={() => setSelectedId(timesheet.id)}
                        >
                          Open
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
        ) : null}

        {selected ? <TimesheetReviewPanel key={selected.id} timesheet={selected} /> : null}
      </div>
    </PortalShell>
  )
}
