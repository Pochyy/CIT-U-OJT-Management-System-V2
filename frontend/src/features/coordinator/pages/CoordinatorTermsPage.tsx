import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarDays, CheckCircle2, Plus } from 'lucide-react'
import { useState } from 'react'

import { activateTerm, createTerm, getTerms, type AcademicTermInput } from '@/features/terms/api'
import {
  createHoliday,
  deleteHoliday,
  getHolidays,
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

function currentSchoolYear(): string {
  const year = new Date().getFullYear()
  return `${year}-${year + 1}`
}

export function CoordinatorTermsPage() {
  const queryClient = useQueryClient()
  const [form, setForm] = useState<AcademicTermInput>({
    name: 'OJT Term',
    schoolYear: currentSchoolYear(),
    semester: 'FIRST',
    startDate: '',
    endDate: '',
    requiredHours: 486,
    active: true,
  })
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [holidayDate, setHolidayDate] = useState('')
  const [holidayName, setHolidayName] = useState('')
  const [holidayMessage, setHolidayMessage] = useState<string | null>(null)
  const [holidayError, setHolidayError] = useState<string | null>(null)

  const termsQuery = useQuery({ queryKey: ['terms'], queryFn: getTerms })
  const terms = termsQuery.data ?? []
  const activeTerm = terms.find((term) => term.active) ?? null

  const holidaysQuery = useQuery({
    queryKey: ['terms', activeTerm?.id, 'holidays'],
    queryFn: () => getHolidays(activeTerm!.id),
    enabled: Boolean(activeTerm),
  })

  const createMutation = useMutation({
    mutationFn: () => createTerm(form),
    onSuccess: async () => {
      setMessage('Academic term created.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['terms'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const activateMutation = useMutation({
    mutationFn: activateTerm,
    onSuccess: async () => {
      setMessage('Academic term activated.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['terms'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const holidayMutation = useMutation({
    mutationFn: () => createHoliday(activeTerm!.id, holidayDate, holidayName),
    onSuccess: async () => {
      setHolidayMessage('Holiday added.')
      setHolidayError(null)
      setHolidayDate('')
      setHolidayName('')
      await queryClient.invalidateQueries({ queryKey: ['terms', activeTerm?.id, 'holidays'] })
    },
    onError: (caught: Error) => {
      setHolidayMessage(null)
      setHolidayError(caught.message)
    },
  })

  const deleteHolidayMutation = useMutation({
    mutationFn: (holidayId: number) => deleteHoliday(activeTerm!.id, holidayId),
    onSuccess: async () => {
      setHolidayMessage('Holiday removed.')
      setHolidayError(null)
      await queryClient.invalidateQueries({ queryKey: ['terms', activeTerm?.id, 'holidays'] })
    },
    onError: (caught: Error) => {
      setHolidayMessage(null)
      setHolidayError(caught.message)
    },
  })

  return (
    <PortalShell
      title="Academic terms"
      description="Define the OJT term dates and required hours, and choose which term is currently active."
    >
      <div className="grid gap-5 lg:grid-cols-[1.2fr_1fr]">
        <div className="space-y-5">
          {message ? <Alert tone="success">{message}</Alert> : null}
          {error ? <Alert tone="error">{error}</Alert> : null}
          {termsQuery.isError ? <Alert tone="error">Unable to load academic terms.</Alert> : null}

          {termsQuery.isPending ? (
            <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
              <Spinner />
              Loading terms…
            </div>
          ) : null}

          {!termsQuery.isPending && !termsQuery.isError && terms.length === 0 ? (
            <EmptyState
              icon={CalendarDays}
              title="No academic terms yet"
              description="Create the first term to start enrolling students and creating placements."
            />
          ) : null}

          {terms.map((term) => (
            <Card key={term.id}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-lg font-bold text-slate-900">{term.name}</h2>
                    {term.active ? <Badge tone="success">Active</Badge> : null}
                  </div>
                  <p className="mt-1 text-sm text-slate-500">
                    {term.schoolYear} · {term.semester} semester
                  </p>
                  <p className="mt-1 text-xs text-slate-500">
                    {formatDate(term.startDate)} – {formatDate(term.endDate)} ·{' '}
                    {term.requiredHours} required hours
                  </p>
                </div>
                {!term.active ? (
                  <Button
                    variant="secondary"
                    onClick={() => activateMutation.mutate(term.id)}
                    disabled={activateMutation.isPending}
                  >
                    <CheckCircle2 className="size-4" aria-hidden="true" />
                    Activate
                  </Button>
                ) : null}
              </div>
            </Card>
          ))}
        </div>

        <div className="space-y-5">
          <Card>
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            <Plus className="size-5 text-brand-700" aria-hidden="true" />
            Create term
          </h2>
          <form
            className="mt-4 space-y-4"
            onSubmit={(event) => {
              event.preventDefault()
              createMutation.mutate()
            }}
          >
            <Input
              label="Term name"
              value={form.name}
              onChange={(event) => setForm({ ...form, name: event.target.value })}
              required
            />
            <div className="grid gap-4 sm:grid-cols-2">
              <Input
                label="School year"
                placeholder="2026-2027"
                value={form.schoolYear}
                onChange={(event) => setForm({ ...form, schoolYear: event.target.value })}
                required
              />
              <Select
                label="Semester"
                value={form.semester}
                onChange={(event) =>
                  setForm({ ...form, semester: event.target.value as AcademicTermInput['semester'] })
                }
              >
                <option value="FIRST">First</option>
                <option value="SECOND">Second</option>
                <option value="SUMMER">Summer</option>
              </Select>
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <Input
                label="Start date"
                type="date"
                value={form.startDate}
                onChange={(event) => setForm({ ...form, startDate: event.target.value })}
                required
              />
              <Input
                label="End date"
                type="date"
                value={form.endDate}
                onChange={(event) => setForm({ ...form, endDate: event.target.value })}
                required
              />
            </div>
            <Input
              label="Required hours"
              type="number"
              min={1}
              step={0.5}
              value={form.requiredHours}
              onChange={(event) =>
                setForm({ ...form, requiredHours: Number(event.target.value) })
              }
              required
            />
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input
                type="checkbox"
                checked={form.active}
                onChange={(event) => setForm({ ...form, active: event.target.checked })}
                className="size-4 rounded border-slate-300"
              />
              Make this the active term
            </label>
            <Button type="submit" fullWidth disabled={createMutation.isPending}>
              {createMutation.isPending ? 'Creating…' : 'Create academic term'}
            </Button>
          </form>
          </Card>

          <Card>
            <h2 className="text-lg font-bold text-slate-900">Term holidays</h2>
            {activeTerm ? (
              <>
                <p className="mt-1 text-sm text-slate-500">
                  Holidays for {activeTerm.name}. They are excluded from absence calculations.
                </p>
                {holidayMessage ? <Alert tone="success" className="mt-3">{holidayMessage}</Alert> : null}
                {holidayError ? <Alert tone="error" className="mt-3">{holidayError}</Alert> : null}
                <form
                  className="mt-4 grid gap-3 sm:grid-cols-[150px_1fr_auto]"
                  onSubmit={(event) => {
                    event.preventDefault()
                    holidayMutation.mutate()
                  }}
                >
                  <Input
                    label="Date"
                    type="date"
                    value={holidayDate}
                    onChange={(event) => setHolidayDate(event.target.value)}
                    required
                  />
                  <Input
                    label="Name"
                    placeholder="Founding anniversary"
                    value={holidayName}
                    onChange={(event) => setHolidayName(event.target.value)}
                    required
                  />
                  <div className="flex items-end">
                    <Button type="submit" disabled={holidayMutation.isPending}>
                      Add
                    </Button>
                  </div>
                </form>
                <div className="mt-4 space-y-2">
                  {holidaysQuery.isPending ? (
                    <div className="flex items-center gap-2 text-sm text-slate-500">
                      <Spinner />
                      Loading holidays…
                    </div>
                  ) : null}
                  {holidaysQuery.data?.length === 0 ? (
                    <p className="text-sm text-slate-500">No holidays configured for this term.</p>
                  ) : null}
                  {holidaysQuery.data?.map((holiday) => (
                    <div
                      key={holiday.id}
                      className="flex items-center justify-between gap-3 rounded-lg border border-slate-200 px-3 py-2"
                    >
                      <div>
                        <p className="text-sm font-semibold text-slate-800">{holiday.name}</p>
                        <p className="text-xs text-slate-500">{formatDate(holiday.date)}</p>
                      </div>
                      <Button
                        variant="secondary"
                        className="px-2.5 py-1.5 text-xs"
                        onClick={() => deleteHolidayMutation.mutate(holiday.id)}
                        disabled={deleteHolidayMutation.isPending}
                      >
                        Remove
                      </Button>
                    </div>
                  ))}
                </div>
              </>
            ) : (
              <p className="mt-2 text-sm text-slate-500">
                Activate a term to configure holidays.
              </p>
            )}
          </Card>
        </div>
      </div>
    </PortalShell>
  )
}
