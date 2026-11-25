import { useQuery } from '@tanstack/react-query'
import { BarChart3, Download } from 'lucide-react'
import { useState } from 'react'

import { exportCoordinatorAttendance, getCoordinatorAttendance } from '@/features/attendance/api'
import { AttendanceStatusBadge } from '@/features/attendance/components/AttendanceStatusBadge'
import type { AttendanceDay, CoordinatorAttendanceRow } from '@/features/attendance/types'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function CoordinatorProgressPage() {
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [exporting, setExporting] = useState(false)
  const [exportError, setExportError] = useState<string | null>(null)
  const [selected, setSelected] = useState<CoordinatorAttendanceRow | null>(null)

  const attendanceQuery = useQuery({
    queryKey: ['attendance', 'coordinator', from, to],
    queryFn: () => getCoordinatorAttendance(from || undefined, to || undefined),
  })

  const data = attendanceQuery.data
  const rows = data?.rows ?? []
  const dayKeys = Object.keys(rows[0]?.days ?? {}).sort()

  const handleExport = async () => {
    if (!data) return
    setExporting(true)
    setExportError(null)
    try {
      await exportCoordinatorAttendance(data.from, data.to)
    } catch (error) {
      setExportError(error instanceof Error ? error.message : 'Unable to export attendance.')
    } finally {
      setExporting(false)
    }
  }

  return (
    <PortalShell
      title="Progress monitoring"
      description="Weekly attendance and OJT hour progress for every accepted placement. Absences are derived from the placement start date."
    >
      <div className="space-y-5">
        <Card className="p-4">
          <div className="flex flex-wrap items-end gap-4">
            <label className="space-y-1 text-xs font-semibold text-slate-500">
              From
              <input
                type="date"
                value={from}
                onChange={(event) => setFrom(event.target.value)}
                className="block rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-800"
              />
            </label>
            <label className="space-y-1 text-xs font-semibold text-slate-500">
              To
              <input
                type="date"
                value={to}
                onChange={(event) => setTo(event.target.value)}
                className="block rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-800"
              />
            </label>
            <Button
              variant="secondary"
              onClick={() => {
                setFrom('')
                setTo('')
              }}
            >
              This week
            </Button>
            <Button className="ml-auto" onClick={handleExport} disabled={!data || exporting}>
              <Download className="size-4" aria-hidden="true" />
              {exporting ? 'Exporting…' : 'Export CSV'}
            </Button>
          </div>
          {data ? (
            <p className="mt-3 text-xs text-slate-500">
              Showing {formatDate(data.from)} to {formatDate(data.to)}
            </p>
          ) : null}
        </Card>

        {exportError ? <Alert tone="error">{exportError}</Alert> : null}
        {attendanceQuery.isError ? (
          <Alert tone="error">
            {attendanceQuery.error instanceof Error
              ? attendanceQuery.error.message
              : 'Unable to load attendance.'}
          </Alert>
        ) : null}

        {attendanceQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading progress…
          </div>
        ) : null}

        {!attendanceQuery.isPending && !attendanceQuery.isError && rows.length === 0 ? (
          <EmptyState
            icon={BarChart3}
            title="No accepted placements"
            description="Attendance appears here once a company accepts a student application."
          />
        ) : null}

        {rows.length > 0 ? (
          <Card className="overflow-hidden p-0">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[980px] text-left text-sm">
                <thead className="bg-slate-50 text-[11px] uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3 font-semibold">Student</th>
                    <th className="px-4 py-3 font-semibold">Company</th>
                    {dayKeys.map((key) => (
                      <th key={key} className="px-3 py-3 text-center font-semibold">
                        {formatDayLabel(key)}
                      </th>
                    ))}
                    <th className="px-4 py-3 font-semibold">Hours</th>
                    <th className="px-4 py-3 text-right font-semibold">Detail</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {rows.map((row) => (
                    <tr key={row.applicationId}>
                      <td className="px-4 py-4">
                        <p className="font-semibold text-slate-900">{row.studentName}</p>
                        <p className="mt-0.5 text-xs text-slate-500">{row.studentNumber}</p>
                      </td>
                      <td className="px-4 py-4">
                        <p className="text-slate-700">{row.companyName}</p>
                        <p className="mt-0.5 text-xs text-slate-500">{row.positionTitle}</p>
                      </td>
                      {dayKeys.map((key) => {
                        const day = row.days[key]
                        return (
                          <td key={key} className="px-2 py-3 text-center">
                            <DayCell day={day} />
                          </td>
                        )
                      })}
                      <td className="px-4 py-4">
                        <p className="text-xs font-semibold text-slate-700">
                          {row.completedHours} / {row.requiredHours} h
                        </p>
                        <div className="mt-1 h-1.5 w-24 overflow-hidden rounded-full bg-slate-100">
                          <div
                            className="h-full rounded-full bg-brand-700"
                            style={{ width: `${Math.min(100, row.progressPercent)}%` }}
                          />
                        </div>
                        <p className="mt-1 text-[11px] text-slate-400">{row.progressPercent}%</p>
                      </td>
                      <td className="px-4 py-4 text-right">
                        <Button
                          variant="secondary"
                          className="px-2.5 py-1.5 text-xs"
                          onClick={() => setSelected(row)}
                        >
                          View
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
        ) : null}
      </div>

      {selected ? (
        <DayDetailDialog row={selected} onClose={() => setSelected(null)} />
      ) : null}
    </PortalShell>
  )
}

function DayCell({ day }: { day?: AttendanceDay }) {
  if (!day) {
    return <span className="text-xs text-slate-300">—</span>
  }
  const color =
    day.status === 'PRESENT'
      ? 'bg-emerald-50 text-emerald-700'
      : day.status === 'LATE'
        ? 'bg-amber-50 text-amber-700'
        : day.status === 'ABSENT'
          ? 'bg-red-50 text-red-700'
          : 'bg-slate-50 text-slate-400'

  return (
    <div className={`mx-auto w-16 rounded-lg px-1.5 py-1 text-[10px] font-semibold ${color}`}>
      <p>{day.status === 'NOT_STARTED' ? '—' : day.status.toLowerCase()}</p>
      {day.timeIn ? <p className="mt-0.5 font-normal">{day.timeIn}</p> : null}
    </div>
  )
}

function DayDetailDialog({
  row,
  onClose,
}: {
  row: CoordinatorAttendanceRow
  onClose: () => void
}) {
  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/45 p-4 py-10"
      role="presentation"
      onClick={onClose}
    >
      <div
        className="w-full max-w-xl rounded-xl bg-white p-6 shadow-xl"
        role="dialog"
        aria-modal="true"
        aria-labelledby="attendance-detail-title"
        onClick={(event) => event.stopPropagation()}
      >
        <h2 id="attendance-detail-title" className="text-lg font-bold text-slate-900">
          {row.studentName}
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          {row.studentNumber} · {row.companyName}
        </p>
        <p className="mt-1 text-xs text-slate-500">
          {row.completedHours} of {row.requiredHours} hours completed
        </p>

        <ul className="mt-5 divide-y divide-slate-100">
          {Object.entries(row.days)
            .sort(([left], [right]) => left.localeCompare(right))
            .map(([key, day]) => (
              <li key={key} className="flex items-center justify-between gap-3 py-3">
                <div>
                  <p className="text-sm font-medium text-slate-800">{formatDate(key)}</p>
                  <p className="text-xs text-slate-500">
                    {day.timeIn ? `In ${day.timeIn}` : 'No time in'}
                    {day.timeOut ? ` · Out ${day.timeOut}` : ''}
                  </p>
                  {day.remarks ? (
                    <p className="mt-1 text-xs italic text-slate-500">{day.remarks}</p>
                  ) : null}
                </div>
                <AttendanceStatusBadge status={day.status} />
              </li>
            ))}
        </ul>

        <div className="mt-5 flex justify-end">
          <Button variant="secondary" onClick={onClose}>
            Close
          </Button>
        </div>
      </div>
    </div>
  )
}

function formatDayLabel(key: string): string {
  const [year, month, day] = key.split('-').map(Number)
  if (!year || !month || !day) return key
  return new Date(year, month - 1, day).toLocaleDateString('en-US', {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
  })
}
