import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { BriefcaseBusiness, CalendarDays, MapPin, Search, Users } from 'lucide-react'
import { useState } from 'react'

import { applyToInternship, getMyApplications } from '@/features/applications/api'
import { ApplicationStatusBadge } from '@/features/applications/components/StatusBadges'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { searchOpenInternships } from '@/features/internships/api'
import type { Internship } from '@/features/internships/types'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function StudentOpportunitiesPage() {
  const queryClient = useQueryClient()
  const [search, setSearch] = useState('')
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [applyTarget, setApplyTarget] = useState<Internship | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const internshipsQuery = useQuery({
    queryKey: ['internships', 'open', query, page],
    queryFn: () => searchOpenInternships(query, page, 9),
  })

  const applicationsQuery = useQuery({
    queryKey: ['applications', 'mine'],
    queryFn: getMyApplications,
  })

  const appliedByInternship = new Map(
    (applicationsQuery.data ?? []).map((application) => [application.internshipId, application]),
  )

  const applyMutation = useMutation({
    mutationFn: ({ internshipId, coverLetter }: { internshipId: number; coverLetter: string }) =>
      applyToInternship(internshipId, coverLetter),
    onSuccess: async () => {
      setApplyTarget(null)
      setActionError(null)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['applications', 'mine'] }),
        queryClient.invalidateQueries({ queryKey: ['internships', 'open'] }),
      ])
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const result = internshipsQuery.data
  const internships = result?.content ?? []

  return (
    <PortalShell
      title="Internship opportunities"
      description="Browse open postings from verified partner companies. Your OJT requirements must be verified before you can apply."
    >
      <div className="space-y-5">
        <form
          className="flex flex-col gap-2 sm:flex-row"
          onSubmit={(event) => {
            event.preventDefault()
            setPage(0)
            setQuery(search)
          }}
        >
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-slate-400" />
            <input
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search by role, company, or skill…"
              className="w-full rounded-lg border border-slate-300 bg-white py-2.5 pl-10 pr-3 text-sm text-slate-900 shadow-sm placeholder:text-slate-400"
            />
          </div>
          <Button type="submit">Search</Button>
        </form>

        {actionError ? <Alert tone="error">{actionError}</Alert> : null}
        {internshipsQuery.isError ? (
          <Alert tone="error">
            {internshipsQuery.error instanceof Error
              ? internshipsQuery.error.message
              : 'Unable to load opportunities.'}
          </Alert>
        ) : null}

        {internshipsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading opportunities…
          </div>
        ) : null}

        {!internshipsQuery.isPending && !internshipsQuery.isError && internships.length === 0 ? (
          <EmptyState
            icon={BriefcaseBusiness}
            title="No open internships"
            description={query ? 'No postings match your search.' : 'Check back soon for new partner postings.'}
          />
        ) : null}

        <div className="grid gap-4 lg:grid-cols-2">
          {internships.map((internship) => {
            const application = appliedByInternship.get(internship.id)
            const remaining = internship.totalSlots - internship.acceptedCount
            return (
              <Card key={internship.id} className="flex flex-col">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h2 className="text-base font-bold text-slate-900">{internship.positionTitle}</h2>
                    <p className="mt-0.5 text-sm font-medium text-brand-800">{internship.companyName}</p>
                  </div>
                  {application ? (
                    <ApplicationStatusBadge status={application.status} />
                  ) : (
                    <Badge tone={remaining > 0 ? 'success' : 'danger'}>
                      {remaining > 0 ? `${remaining} slot${remaining === 1 ? '' : 's'} left` : 'full'}
                    </Badge>
                  )}
                </div>

                <p className="mt-3 line-clamp-3 text-sm leading-relaxed text-slate-500">
                  {internship.description}
                </p>

                <div className="mt-4 flex flex-wrap gap-2">
                  {internship.requiredSkills.map((skill) => (
                    <span
                      key={skill}
                      className="rounded-full bg-slate-100 px-2.5 py-1 text-[11px] font-semibold text-slate-600"
                    >
                      {skill}
                    </span>
                  ))}
                </div>

                <dl className="mt-4 grid grid-cols-2 gap-3 border-t border-slate-100 pt-4 text-xs">
                  <div className="flex items-center gap-2 text-slate-500">
                    <MapPin className="size-3.5" />
                    <span>{internship.workSetup}</span>
                  </div>
                  <div className="flex items-center gap-2 text-slate-500">
                    <Users className="size-3.5" />
                    <span>
                      {internship.acceptedCount}/{internship.totalSlots} accepted
                    </span>
                  </div>
                  <div className="flex items-center gap-2 text-slate-500">
                    <CalendarDays className="size-3.5" />
                    <span>Apply by {formatDate(internship.deadline)}</span>
                  </div>
                  <div className="text-slate-500">Starts {formatDate(internship.startDate)}</div>
                </dl>

                <div className="mt-5 flex items-center justify-between gap-3">
                  <span className="text-xs text-slate-400">
                    {internship.requiredHours ? `${internship.requiredHours} OJT hours` : 'Hours TBD'}
                  </span>
                  {application ? (
                    <Button variant="secondary" disabled>
                      Applied
                    </Button>
                  ) : (
                    <Button
                      onClick={() => setApplyTarget(internship)}
                      disabled={remaining <= 0 || applyMutation.isPending}
                    >
                      {remaining <= 0 ? 'Slots full' : 'Apply'}
                    </Button>
                  )}
                </div>
              </Card>
            )
          })}
        </div>

        {result && result.totalPages > 1 ? (
          <div className="flex items-center justify-between">
            <Button
              variant="secondary"
              disabled={page === 0}
              onClick={() => setPage((current) => Math.max(0, current - 1))}
            >
              Previous
            </Button>
            <span className="text-xs text-slate-500">
              Page {result.page + 1} of {result.totalPages}
            </span>
            <Button
              variant="secondary"
              disabled={page + 1 >= result.totalPages}
              onClick={() => setPage((current) => current + 1)}
            >
              Next
            </Button>
          </div>
        ) : null}
      </div>

      {applyTarget ? (
        <ApplyDialog
          key={applyTarget.id}
          internship={applyTarget}
          isSubmitting={applyMutation.isPending}
          error={applyMutation.error instanceof Error ? applyMutation.error.message : null}
          onClose={() => {
            applyMutation.reset()
            setApplyTarget(null)
          }}
          onSubmit={(coverLetter) =>
            applyMutation.mutate({ internshipId: applyTarget.id, coverLetter })
          }
        />
      ) : null}
    </PortalShell>
  )
}

function ApplyDialog({
  internship,
  isSubmitting,
  error,
  onClose,
  onSubmit,
}: {
  internship: Internship
  isSubmitting: boolean
  error: string | null
  onClose: () => void
  onSubmit: (coverLetter: string) => void
}) {
  const [coverLetter, setCoverLetter] = useState('')

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4"
      role="presentation"
      onClick={onClose}
    >
      <div
        className="w-full max-w-lg rounded-xl bg-white p-6 shadow-xl"
        role="dialog"
        aria-modal="true"
        aria-labelledby="apply-title"
        onClick={(event) => event.stopPropagation()}
      >
        <h2 id="apply-title" className="text-lg font-bold text-slate-900">
          Apply to {internship.positionTitle}
        </h2>
        <p className="mt-1 text-sm text-slate-500">{internship.companyName}</p>

        {error ? (
          <Alert tone="error" className="mt-4">
            {error}
          </Alert>
        ) : null}

        <label htmlFor="cover-letter" className="mt-5 block text-sm font-semibold text-slate-700">
          Cover letter (optional)
        </label>
        <textarea
          id="cover-letter"
          value={coverLetter}
          onChange={(event) => setCoverLetter(event.target.value)}
          rows={5}
          maxLength={4000}
          placeholder="Tell the company why you are a good fit."
          className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 shadow-sm focus:border-brand-600"
        />

        <div className="mt-6 flex justify-end gap-2">
          <Button variant="secondary" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button onClick={() => onSubmit(coverLetter)} disabled={isSubmitting}>
            {isSubmitting ? 'Submitting…' : 'Submit application'}
          </Button>
        </div>
      </div>
    </div>
  )
}
