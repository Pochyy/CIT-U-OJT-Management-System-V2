import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { BriefcaseBusiness } from 'lucide-react'
import { useState } from 'react'

import { PortalShell } from '@/features/dashboard/PortalShell'
import {
  getCompanyPlacements,
  getCompanySupervisors,
  updateCompanyPlacement,
  type CompanySupervisor,
  type Placement,
  type PlacementStatus,
} from '@/features/placements/api'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'

function PlacementEditor({
  placement,
  supervisors,
}: {
  placement: Placement
  supervisors: CompanySupervisor[]
}) {
  const queryClient = useQueryClient()
  const [supervisorId, setSupervisorId] = useState(
    placement.supervisorId ? String(placement.supervisorId) : '',
  )
  const [status, setStatus] = useState<PlacementStatus>(placement.status)
  const [endDate, setEndDate] = useState(placement.endDate ?? '')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const mutation = useMutation({
    mutationFn: () =>
      updateCompanyPlacement(placement.id, {
        supervisorId: supervisorId ? Number(supervisorId) : null,
        endDate: endDate || null,
        status,
      }),
    onSuccess: async () => {
      setMessage('Placement updated.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['company', 'placements'] })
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
          <p className="font-semibold text-slate-900">{placement.studentName}</p>
          <p className="mt-0.5 text-sm text-slate-500">
            {placement.studentNumber} · {placement.positionTitle}
          </p>
          <p className="mt-0.5 text-xs text-slate-500">
            {placement.termName ?? 'No term linked'} · started {formatDate(placement.startDate)}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Badge
            tone={
              placement.status === 'ACTIVE'
                ? 'success'
                : placement.status === 'COMPLETED'
                  ? 'brand'
                  : 'danger'
            }
          >
            {placement.status}
          </Badge>
          <Badge
            tone={
              placement.moaStatus === 'VALID'
                ? 'success'
                : placement.moaStatus === 'NOT_SET'
                  ? 'warning'
                  : 'danger'
            }
          >
            MOA {placement.moaStatus.replaceAll('_', ' ').toLowerCase()}
          </Badge>
        </div>
      </div>

      <div className="mt-4">
        <div className="flex items-center justify-between text-xs text-slate-500">
          <span>
            {placement.completedHours} / {placement.requiredHours} hours
          </span>
          <span>{placement.progressPercent}%</span>
        </div>
        <div className="mt-1 h-1.5 overflow-hidden rounded-full bg-slate-100">
          <div
            className="h-full rounded-full bg-brand-700"
            style={{ width: `${Math.min(100, placement.progressPercent)}%` }}
          />
        </div>
      </div>

      {message ? <Alert tone="success" className="mt-4">{message}</Alert> : null}
      {error ? <Alert tone="error" className="mt-4">{error}</Alert> : null}

      <div className="mt-4 grid gap-3 sm:grid-cols-3">
        <Select
          label="Supervisor"
          value={supervisorId}
          onChange={(event) => setSupervisorId(event.target.value)}
        >
          <option value="">Not assigned</option>
          {supervisors.map((supervisor) => (
            <option key={supervisor.id} value={supervisor.id}>
              {supervisor.firstName} {supervisor.lastName}
            </option>
          ))}
        </Select>
        <Select
          label="Status"
          value={status}
          onChange={(event) => setStatus(event.target.value as PlacementStatus)}
        >
          <option value="ACTIVE">Active</option>
          <option value="COMPLETED">Completed</option>
          <option value="TERMINATED">Terminated</option>
        </Select>
        <Input
          label="End date"
          type="date"
          value={endDate}
          onChange={(event) => setEndDate(event.target.value)}
        />
      </div>
      <div className="mt-3">
        <Button onClick={() => mutation.mutate()} disabled={mutation.isPending}>
          {mutation.isPending ? 'Saving…' : 'Save placement'}
        </Button>
      </div>
    </Card>
  )
}

export function CompanyPlacementsPage() {
  const placementsQuery = useQuery({
    queryKey: ['company', 'placements'],
    queryFn: getCompanyPlacements,
  })
  const supervisorsQuery = useQuery({
    queryKey: ['company', 'supervisors'],
    queryFn: getCompanySupervisors,
  })

  const placements = placementsQuery.data ?? []

  return (
    <PortalShell
      title="OJT placements"
      description="Accepted interns, assigned supervisors, placement dates, and completion status."
    >
      <div className="space-y-5">
        {placementsQuery.isError ? <Alert tone="error">Unable to load placements.</Alert> : null}

        {placementsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading placements…
          </div>
        ) : null}

        {!placementsQuery.isPending && !placementsQuery.isError && placements.length === 0 ? (
          <EmptyState
            icon={BriefcaseBusiness}
            title="No placements yet"
            description="Placements appear after you accept a student application."
          />
        ) : null}

        <div className="grid gap-4">
          {placements.map((placement) => (
            <PlacementEditor
              key={placement.id}
              placement={placement}
              supervisors={supervisorsQuery.data ?? []}
            />
          ))}
        </div>
      </div>
    </PortalShell>
  )
}
