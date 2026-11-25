import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus, Trash2, UserRound } from 'lucide-react'
import { useState } from 'react'

import { PortalShell } from '@/features/dashboard/PortalShell'
import {
  createCompanySupervisor,
  deleteCompanySupervisor,
  getCompanySupervisors,
  updateCompanySupervisor,
  type CompanySupervisorInput,
} from '@/features/placements/api'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Spinner } from '@/shared/ui/Spinner'

const EMPTY_FORM: CompanySupervisorInput = {
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  position: '',
}

export function CompanySupervisorsPage() {
  const queryClient = useQueryClient()
  const [form, setForm] = useState<CompanySupervisorInput>(EMPTY_FORM)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const supervisorsQuery = useQuery({
    queryKey: ['company', 'supervisors'],
    queryFn: getCompanySupervisors,
  })

  const resetForm = () => {
    setForm(EMPTY_FORM)
    setEditingId(null)
  }

  const saveMutation = useMutation({
    mutationFn: () =>
      editingId
        ? updateCompanySupervisor(editingId, form)
        : createCompanySupervisor(form),
    onSuccess: async () => {
      setMessage(editingId ? 'Supervisor updated.' : 'Supervisor added.')
      setError(null)
      resetForm()
      await queryClient.invalidateQueries({ queryKey: ['company', 'supervisors'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const deleteMutation = useMutation({
    mutationFn: deleteCompanySupervisor,
    onSuccess: async () => {
      setMessage('Supervisor removed.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['company', 'supervisors'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const supervisors = supervisorsQuery.data ?? []

  return (
    <PortalShell
      title="Company supervisors"
      description="Maintain the company supervisors who can be assigned to OJT placements."
    >
      <div className="grid gap-5 lg:grid-cols-[1fr_1.2fr]">
        <Card>
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            <Plus className="size-5 text-brand-700" aria-hidden="true" />
            {editingId ? 'Edit supervisor' : 'Add supervisor'}
          </h2>
          <form
            className="mt-4 space-y-4"
            onSubmit={(event) => {
              event.preventDefault()
              saveMutation.mutate()
            }}
          >
            <div className="grid gap-4 sm:grid-cols-2">
              <Input
                label="First name"
                value={form.firstName}
                onChange={(event) => setForm({ ...form, firstName: event.target.value })}
                required
              />
              <Input
                label="Last name"
                value={form.lastName}
                onChange={(event) => setForm({ ...form, lastName: event.target.value })}
                required
              />
            </div>
            <Input
              label="Email"
              type="email"
              value={form.email}
              onChange={(event) => setForm({ ...form, email: event.target.value })}
              required
            />
            <div className="grid gap-4 sm:grid-cols-2">
              <Input
                label="Phone"
                value={form.phone}
                onChange={(event) => setForm({ ...form, phone: event.target.value })}
              />
              <Input
                label="Position"
                placeholder="Engineering Manager"
                value={form.position}
                onChange={(event) => setForm({ ...form, position: event.target.value })}
              />
            </div>
            <div className="flex gap-2">
              <Button type="submit" disabled={saveMutation.isPending}>
                {saveMutation.isPending ? 'Saving…' : editingId ? 'Save changes' : 'Add supervisor'}
              </Button>
              {editingId ? (
                <Button variant="secondary" onClick={resetForm}>
                  Cancel
                </Button>
              ) : null}
            </div>
          </form>
        </Card>

        <div className="space-y-4">
          {message ? <Alert tone="success">{message}</Alert> : null}
          {error ? <Alert tone="error">{error}</Alert> : null}
          {supervisorsQuery.isError ? (
            <Alert tone="error">Unable to load company supervisors.</Alert>
          ) : null}

          {supervisorsQuery.isPending ? (
            <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
              <Spinner />
              Loading supervisors…
            </div>
          ) : null}

          {!supervisorsQuery.isPending && !supervisorsQuery.isError && supervisors.length === 0 ? (
            <EmptyState
              icon={UserRound}
              title="No supervisors yet"
              description="Add a supervisor so you can assign them to accepted placements."
            />
          ) : null}

          {supervisors.map((supervisor) => (
            <Card key={supervisor.id}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <p className="font-semibold text-slate-900">
                    {supervisor.firstName} {supervisor.lastName}
                  </p>
                  <p className="mt-0.5 text-sm text-slate-500">
                    {supervisor.position ?? 'Supervisor'} · {supervisor.email}
                  </p>
                  {supervisor.phone ? (
                    <p className="mt-0.5 text-xs text-slate-500">{supervisor.phone}</p>
                  ) : null}
                </div>
                <div className="flex gap-2">
                  <Button
                    variant="secondary"
                    className="px-2.5 py-1.5 text-xs"
                    onClick={() => {
                      setEditingId(supervisor.id)
                      setForm({
                        firstName: supervisor.firstName,
                        lastName: supervisor.lastName,
                        email: supervisor.email,
                        phone: supervisor.phone ?? '',
                        position: supervisor.position ?? '',
                      })
                      setMessage(null)
                      setError(null)
                    }}
                  >
                    <Pencil className="size-3.5" aria-hidden="true" />
                    Edit
                  </Button>
                  <Button
                    variant="secondary"
                    className="px-2.5 py-1.5 text-xs text-red-700"
                    onClick={() => {
                      if (window.confirm('Remove this supervisor?')) {
                        deleteMutation.mutate(supervisor.id)
                      }
                    }}
                    disabled={deleteMutation.isPending}
                  >
                    <Trash2 className="size-3.5" aria-hidden="true" />
                    Remove
                  </Button>
                </div>
              </div>
            </Card>
          ))}
        </div>
      </div>
    </PortalShell>
  )
}
