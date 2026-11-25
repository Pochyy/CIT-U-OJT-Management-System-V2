import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarCheck, Clock, Download, LogIn, LogOut } from 'lucide-react'
import { useState } from 'react'

import { downloadStudentDtr, getStudentAttendance, timeIn, timeOut } from '@/features/attendance/api'
import { AttendanceStatusBadge } from '@/features/attendance/components/AttendanceStatusBadge'
import { StudentSupervisionSections } from '@/features/attendance/components/StudentSupervisionSections'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function StudentAttendancePage() {
  const queryClient = useQueryClient()
  const [actionError, setActionError] = useState<string | null>(null)
  const [dtrDownloading, setDtrDownloading] = useState(false)

  const attendanceQuery = useQuery({
    queryKey: ['attendance', 'student'],
    queryFn: getStudentAttendance,
  })

  const clockMutation = useMutation({
    mutationFn: (action: 'in' | 'out') => (action === 'in' ? timeIn() : timeOut()),
    onSuccess: async () => {
      setActionError(null)
      await queryClient.invalidateQueries({ queryKey: ['attendance', 'student'] })
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const noPlacement =
    attendanceQuery.isError &&
    (attendanceQuery.error as { status?: number } | null)?.status === 404
  const data = attendanceQuery.data
  const summary = data?.summary

  return (
    <PortalShell
      title="Attendance"
      description="Clock in and out for your accepted OJT placement. Times are recorded in the school's Asia/Manila timezone."
    >
      <div className="space-y-5">
        {actionError ? <Alert tone="error">{actionError}</Alert> : null}

        {attendanceQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading attendance…
          </div>
        ) : null}

        {noPlacement ? (
          <EmptyState
            icon={CalendarCheck}
            title="No active internship"
            description="Attendance becomes available after a company accepts your application."
          />
        ) : null}

        {attendanceQuery.isError && !noPlacement ? (
          <Alert tone="error">
            {attendanceQuery.error instanceof Error
              ? attendanceQuery.error.message
              : 'Unable to load attendance.'}
          </Alert>
        ) : null}

        {summary ? (
          <>
            <Card>
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">
                    Active placement
                  </p>
                  <h2 className="mt-1 text-lg font-bold text-slate-900">{summary.positionTitle}</h2>
                  <p className="text-sm font-medium text-brand-800">{summary.companyName}</p>
                  <p className="mt-1 text-xs text-slate-500">
                    Started {formatDate(summary.startDate)} · {summary.requiredHours} required hours
                  </p>
                </div>
                <AttendanceStatusBadge status={summary.todayStatus} />
              </div>

              <div className="mt-5 grid gap-4 rounded-lg bg-slate-50 p-4 sm:grid-cols-3">
                <div className="flex items-center gap-3">
                  <span className="flex size-9 items-center justify-center rounded-lg bg-white text-brand-800 shadow-sm">
                    <LogIn className="size-4" aria-hidden="true" />
                  </span>
                  <div>
                    <p className="text-xs text-slate-400">Time in</p>
                    <p className="text-sm font-semibold text-slate-800">
                      {summary.todayTimeIn ?? '—'}
                    </p>
                  </div>
                </div>
                <div className="flex items-center gap-3">
                  <span className="flex size-9 items-center justify-center rounded-lg bg-white text-brand-800 shadow-sm">
                    <LogOut className="size-4" aria-hidden="true" />
                  </span>
                  <div>
                    <p className="text-xs text-slate-400">Time out</p>
                    <p className="text-sm font-semibold text-slate-800">
                      {summary.todayTimeOut ?? '—'}
                    </p>
                  </div>
                </div>
                <div className="flex items-center gap-3">
                  <span className="flex size-9 items-center justify-center rounded-lg bg-white text-brand-800 shadow-sm">
                    <Clock className="size-4" aria-hidden="true" />
                  </span>
                  <div>
                    <p className="text-xs text-slate-400">Completed</p>
                    <p className="text-sm font-semibold text-slate-800">
                      {summary.completedHours} / {summary.requiredHours} h
                    </p>
                  </div>
                </div>
              </div>

              <div className="mt-4">
                <div className="flex items-center justify-between text-xs text-slate-500">
                  <span>OJT hours progress</span>
                  <span className="font-semibold text-slate-700">{summary.progressPercent}%</span>
                </div>
                <div className="mt-2 h-2.5 overflow-hidden rounded-full bg-slate-100">
                  <div
                    className="h-full rounded-full bg-brand-700 transition-all"
                    style={{ width: `${Math.min(100, summary.progressPercent)}%` }}
                  />
                </div>
              </div>

              <div className="mt-5 flex flex-wrap gap-2">
                <Button
                  onClick={() => clockMutation.mutate('in')}
                  disabled={!summary.canTimeIn || clockMutation.isPending}
                >
                  <LogIn className="size-4" aria-hidden="true" />
                  {summary.canTimeIn ? 'Time In' : 'Timed in'}
                </Button>
                <Button
                  variant="secondary"
                  onClick={() => clockMutation.mutate('out')}
                  disabled={!summary.canTimeOut || clockMutation.isPending}
                >
                  <LogOut className="size-4" aria-hidden="true" />
                  {summary.canTimeOut ? 'Time Out' : summary.todayTimeOut ? 'Timed out' : 'Time Out'}
                </Button>
                {!summary.canTimeIn && !summary.canTimeOut ? (
                  <span className="self-center text-xs text-slate-500">
                    Today&apos;s attendance is complete.
                  </span>
                ) : null}
                <Button
                  variant="secondary"
                  className="ml-auto"
                  onClick={async () => {
                    setActionError(null)
                    setDtrDownloading(true)
                    try {
                      await downloadStudentDtr()
                    } catch (error) {
                      setActionError(error instanceof Error ? error.message : 'Unable to download DTR.')
                    } finally {
                      setDtrDownloading(false)
                    }
                  }}
                  disabled={dtrDownloading}
                >
                  <Download className="size-4" aria-hidden="true" />
                  {dtrDownloading ? 'Downloading…' : 'Download DTR'}
                </Button>
              </div>
            </Card>

            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-6">
              <Stat label="Expected days" value={summary.expectedDays} />
              <Stat label="Present" value={summary.presentDays} />
              <Stat label="Late" value={summary.lateDays} />
              <Stat label="Leave" value={summary.leaveDays} />
              <Stat label="Absent" value={summary.absentDays} />
              <Stat label="Attendance rate" value={`${summary.attendanceRate}%`} />
            </div>

            <Card className="overflow-hidden p-0">
              <div className="border-b border-slate-100 px-5 py-4">
                <h2 className="text-sm font-bold text-slate-900">Recent attendance</h2>
              </div>
              {data.recent.length === 0 ? (
                <p className="px-5 py-6 text-sm text-slate-500">No attendance records yet.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[640px] text-left text-sm">
                    <thead className="bg-slate-50 text-[11px] uppercase tracking-wide text-slate-500">
                      <tr>
                        <th className="px-5 py-3 font-semibold">Date</th>
                        <th className="px-5 py-3 font-semibold">Time in</th>
                        <th className="px-5 py-3 font-semibold">Time out</th>
                        <th className="px-5 py-3 font-semibold">Hours</th>
                        <th className="px-5 py-3 font-semibold">Status</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {data.recent.map((record) => (
                        <tr key={record.date}>
                          <td className="px-5 py-3 font-medium text-slate-800">
                            {formatDate(record.date)}
                          </td>
                          <td className="px-5 py-3 text-slate-600">{record.timeIn ?? '—'}</td>
                          <td className="px-5 py-3 text-slate-600">{record.timeOut ?? '—'}</td>
                          <td className="px-5 py-3 text-slate-600">
                            {record.minutesWorked == null
                              ? '—'
                              : `${(record.minutesWorked / 60).toFixed(1)} h`}
                          </td>
                          <td className="px-5 py-3">
                            <AttendanceStatusBadge status={record.status} />
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>

            <StudentSupervisionSections />
          </>
        ) : null}
      </div>
    </PortalShell>
  )
}

function Stat({ label, value }: { label: string; value: string | number }) {
  return (
    <Card className="p-5">
      <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">{label}</p>
      <p className="mt-2 text-2xl font-bold text-slate-900">{value}</p>
    </Card>
  )
}
