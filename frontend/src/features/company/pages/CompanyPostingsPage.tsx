import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { BriefcaseBusiness, Pencil, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'

import { PortalShell } from '@/features/dashboard/PortalShell'
import {
  changeInternshipStatus,
  createInternship,
  deleteInternship,
  getCompanyInternships,
  updateInternship,
} from '@/features/internships/api'
import type { Internship, InternshipInput } from '@/features/internships/types'
import { InternshipStatusBadge } from '@/features/applications/components/StatusBadges'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

type DialogState = { mode: 'create' } | { mode: 'edit'; internship: Internship } | null

export function CompanyPostingsPage() {
  const queryClient = useQueryClient()
  const [dialog, setDialog] = useState<DialogState>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const postingsQuery = useQuery({
    queryKey: ['internships', 'company'],
    queryFn: getCompanyInternships,
  })

  const saveMutation = useMutation({
    mutationFn: ({ id, input }: { id?: number; input: InternshipInput }) =>
      id ? updateInternship(id, input) : createInternship(input),
    onSuccess: async () => {
      setDialog(null)
      setActionError(null)
      await queryClient.invalidateQueries({ queryKey: ['internships', 'company'] })
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const statusMutation = useMutation({
    mutationFn: ({ id, status }: { id: number; status: 'OPEN' | 'CLOSED' }) =>
      changeInternshipStatus(id, status),
    onSuccess: async () => {
      setActionError(null)
      await queryClient.invalidateQueries({ queryKey: ['internships', 'company'] })
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const deleteMutation = useMutation({
    mutationFn: deleteInternship,
    onSuccess: async () => {
      setActionError(null)
      await queryClient.invalidateQueries({ queryKey: ['internships', 'company'] })
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const postings = postingsQuery.data ?? []

  return (
    <PortalShell
      title="Internship postings"
      description="Create, edit, publish, and close internship opportunities. Applications are accepted only while a posting is open."
    >
      <div className="space-y-5">
        <div className="flex items-center justify-between gap-3">
          <p className="text-sm text-slate-500">
            {postings.length} posting{postings.length === 1 ? '' : 's'}
          </p>
          <Button onClick={() => setDialog({ mode: 'create' })}>
            <Plus className="size-4" aria-hidden="true" />
            New posting
          </Button>
        </div>

        {actionError ? <Alert tone="error">{actionError}</Alert> : null}
        {postingsQuery.isError ? (
          <Alert tone="error">
            {postingsQuery.error instanceof Error
              ? postingsQuery.error.message
              : 'Unable to load postings.'}
          </Alert>
        ) : null}

        {postingsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading postings…
          </div>
        ) : null}

        {!postingsQuery.isPending && !postingsQuery.isError && postings.length === 0 ? (
          <EmptyState
            icon={BriefcaseBusiness}
            title="No internship postings"
            description="Create a draft posting, review the details, then publish it to students."
          />
        ) : null}

        <div className="grid gap-4">
          {postings.map((posting) => (
            <Card key={posting.id}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-base font-bold text-slate-900">{posting.positionTitle}</h2>
                    <InternshipStatusBadge status={posting.status} />
                  </div>
                  <p className="mt-1 text-xs text-slate-500">
                    {posting.department} · {posting.workSetup} · Apply by {formatDate(posting.deadline)}
                  </p>
                </div>
                <div className="text-right text-xs text-slate-500">
                  <p className="font-semibold text-slate-800">
                    {posting.acceptedCount}/{posting.totalSlots} slots accepted
                  </p>
                  <p className="mt-0.5">{posting.applicationsCount} applications</p>
                </div>
              </div>

              <p className="mt-3 line-clamp-2 text-sm leading-relaxed text-slate-500">
                {posting.description}
              </p>

              <div className="mt-4 flex flex-wrap gap-2">
                {posting.requiredSkills.map((skill) => (
                  <span
                    key={skill}
                    className="rounded-full bg-slate-100 px-2.5 py-1 text-[11px] font-semibold text-slate-600"
                  >
                    {skill}
                  </span>
                ))}
              </div>

              <div className="mt-4 flex flex-wrap justify-end gap-2 border-t border-slate-100 pt-4">
                {posting.status !== 'CLOSED' ? (
                  <Button
                    variant="secondary"
                    className="px-3 py-2 text-xs"
                    onClick={() => setDialog({ mode: 'edit', internship: posting })}
                  >
                    <Pencil className="size-3.5" aria-hidden="true" />
                    Edit
                  </Button>
                ) : null}

                {posting.status === 'DRAFT' ? (
                  <Button
                    className="px-3 py-2 text-xs"
                    disabled={statusMutation.isPending}
                    onClick={() => statusMutation.mutate({ id: posting.id, status: 'OPEN' })}
                  >
                    Publish
                  </Button>
                ) : null}

                {posting.status === 'OPEN' ? (
                  <Button
                    variant="secondary"
                    className="px-3 py-2 text-xs"
                    disabled={statusMutation.isPending}
                    onClick={() => statusMutation.mutate({ id: posting.id, status: 'CLOSED' })}
                  >
                    Close
                  </Button>
                ) : null}

                {posting.status === 'CLOSED' ? (
                  <Button
                    className="px-3 py-2 text-xs"
                    disabled={statusMutation.isPending}
                    onClick={() => statusMutation.mutate({ id: posting.id, status: 'OPEN' })}
                  >
                    Reopen
                  </Button>
                ) : null}

                {posting.status === 'DRAFT' ? (
                  <Button
                    variant="secondary"
                    className="border-red-200 px-3 py-2 text-xs text-red-700 hover:bg-red-50"
                    disabled={deleteMutation.isPending}
                    onClick={() => deleteMutation.mutate(posting.id)}
                  >
                    <Trash2 className="size-3.5" aria-hidden="true" />
                    Delete
                  </Button>
                ) : null}
              </div>
            </Card>
          ))}
        </div>
      </div>

      {dialog ? (
        <PostingDialog
          key={dialog.mode === 'edit' ? `edit-${dialog.internship.id}` : 'create'}
          initial={dialog.mode === 'edit' ? dialog.internship : null}
          isSubmitting={saveMutation.isPending}
          error={saveMutation.error instanceof Error ? saveMutation.error.message : null}
          onClose={() => {
            saveMutation.reset()
            setDialog(null)
          }}
          onSubmit={(input) =>
            saveMutation.mutate({
              id: dialog.mode === 'edit' ? dialog.internship.id : undefined,
              input,
            })
          }
        />
      ) : null}
    </PortalShell>
  )
}

function PostingDialog({
  initial,
  isSubmitting,
  error,
  onClose,
  onSubmit,
}: {
  initial: Internship | null
  isSubmitting: boolean
  error: string | null
  onClose: () => void
  onSubmit: (input: InternshipInput) => void
}) {
  const [positionTitle, setPositionTitle] = useState(initial?.positionTitle ?? '')
  const [department, setDepartment] = useState(initial?.department ?? '')
  const [description, setDescription] = useState(initial?.description ?? '')
  const [skills, setSkills] = useState(initial?.requiredSkills.join(', ') ?? '')
  const [totalSlots, setTotalSlots] = useState(String(initial?.totalSlots ?? 1))
  const [requiredHours, setRequiredHours] = useState(String(initial?.requiredHours ?? 486))
  const [workSetup, setWorkSetup] = useState(initial?.workSetup ?? 'Hybrid')
  const [startDate, setStartDate] = useState(initial?.startDate?.slice(0, 10) ?? '')
  const [deadline, setDeadline] = useState(initial?.deadline?.slice(0, 10) ?? '')
  const [localError, setLocalError] = useState<string | null>(null)

  const submit = (event: React.FormEvent) => {
    event.preventDefault()
    setLocalError(null)

    const parsedSkills = skills
      .split(',')
      .map((skill) => skill.trim())
      .filter(Boolean)

    if (!positionTitle.trim() || !department.trim() || !description.trim()) {
      setLocalError('Position, department, and description are required.')
      return
    }
    if (parsedSkills.length === 0) {
      setLocalError('Add at least one required skill.')
      return
    }
    const slots = Number(totalSlots)
    if (!Number.isInteger(slots) || slots < 1) {
      setLocalError('Total slots must be at least 1.')
      return
    }
    if (!startDate || !deadline) {
      setLocalError('Start date and deadline are required.')
      return
    }

    onSubmit({
      positionTitle: positionTitle.trim(),
      department: department.trim(),
      description: description.trim(),
      requiredSkills: parsedSkills,
      totalSlots: slots,
      requiredHours: requiredHours ? Number(requiredHours) : null,
      workSetup: workSetup.trim(),
      startDate,
      deadline,
    })
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/45 p-4 py-10"
      role="presentation"
      onClick={onClose}
    >
      <form
        className="w-full max-w-2xl rounded-xl bg-white p-6 shadow-xl"
        role="dialog"
        aria-modal="true"
        aria-labelledby="posting-title"
        onClick={(event) => event.stopPropagation()}
        onSubmit={submit}
      >
        <h2 id="posting-title" className="text-lg font-bold text-slate-900">
          {initial ? 'Edit posting' : 'New internship posting'}
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Drafts are visible only to your company until published.
        </p>

        {localError || error ? (
          <Alert tone="error" className="mt-4">
            {localError ?? error}
          </Alert>
        ) : null}

        <div className="mt-5 grid gap-4 sm:grid-cols-2">
          <label className="space-y-1 text-sm font-semibold text-slate-700 sm:col-span-2">
            Position title
            <input
              value={positionTitle}
              onChange={(event) => setPositionTitle(event.target.value)}
              required
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>

          <label className="space-y-1 text-sm font-semibold text-slate-700">
            Department
            <input
              value={department}
              onChange={(event) => setDepartment(event.target.value)}
              required
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>

          <label className="space-y-1 text-sm font-semibold text-slate-700">
            Work setup
            <input
              value={workSetup}
              onChange={(event) => setWorkSetup(event.target.value)}
              required
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>

          <label className="space-y-1 text-sm font-semibold text-slate-700 sm:col-span-2">
            Description
            <textarea
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              rows={4}
              required
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>

          <label className="space-y-1 text-sm font-semibold text-slate-700 sm:col-span-2">
            Required skills (comma separated)
            <input
              value={skills}
              onChange={(event) => setSkills(event.target.value)}
              placeholder="Java, SQL, Communication"
              required
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>

          <label className="space-y-1 text-sm font-semibold text-slate-700">
            Total slots
            <input
              type="number"
              min={1}
              max={1000}
              value={totalSlots}
              onChange={(event) => setTotalSlots(event.target.value)}
              required
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>

          <label className="space-y-1 text-sm font-semibold text-slate-700">
            Required OJT hours
            <input
              type="number"
              min={0}
              step="0.01"
              value={requiredHours}
              onChange={(event) => setRequiredHours(event.target.value)}
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>

          <label className="space-y-1 text-sm font-semibold text-slate-700">
            Start date
            <input
              type="date"
              value={startDate}
              onChange={(event) => setStartDate(event.target.value)}
              required
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>

          <label className="space-y-1 text-sm font-semibold text-slate-700">
            Application deadline
            <input
              type="date"
              value={deadline}
              onChange={(event) => setDeadline(event.target.value)}
              required
              className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal text-slate-900"
            />
          </label>
        </div>

        <div className="mt-6 flex justify-end gap-2">
          <Button variant="secondary" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button type="submit" disabled={isSubmitting}>
            {isSubmitting ? 'Saving…' : initial ? 'Save changes' : 'Create draft'}
          </Button>
        </div>
      </form>
    </div>
  )
}
