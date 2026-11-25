import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CheckCircle2, Inbox, ListChecks, XCircle } from 'lucide-react'
import { useState } from 'react'

import { decideApplication, getCompanyApplications } from '@/features/applications/api'
import { ApplicationStatusBadge } from '@/features/applications/components/StatusBadges'
import type { ApplicationStatus, CompanyApplication } from '@/features/applications/types'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

type StatusFilter = ApplicationStatus | 'ALL'

export function CompanyApplicantsPage() {
  const queryClient = useQueryClient()
  const [filter, setFilter] = useState<StatusFilter>('ALL')
  const [selected, setSelected] = useState<CompanyApplication | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const applicationsQuery = useQuery({
    queryKey: ['applications', 'company', filter],
    queryFn: () => getCompanyApplications(filter),
  })

  const decisionMutation = useMutation({
    mutationFn: ({
      id,
      status,
      notes,
    }: {
      id: number
      status: 'SHORTLISTED' | 'ACCEPTED' | 'REJECTED'
      notes: string
    }) => decideApplication(id, status, notes),
    onSuccess: async () => {
      setSelected(null)
      setActionError(null)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['applications', 'company'] }),
        queryClient.invalidateQueries({ queryKey: ['internships', 'company'] }),
        queryClient.invalidateQueries({ queryKey: ['internships', 'open'] }),
      ])
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const applications = applicationsQuery.data ?? []

  return (
    <PortalShell
      title="Applicants"
      description="Review student applications, shortlist candidates, and accept them into an available slot."
    >
      <div className="space-y-5">
        <Card className="p-4">
          <div className="flex flex-wrap items-end gap-4">
            <label className="space-y-1 text-xs font-semibold text-slate-500">
              Status
              <select
                value={filter}
                onChange={(event) => setFilter(event.target.value as StatusFilter)}
                className="block min-w-44 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-800"
              >
                <option value="ALL">All applicants</option>
                <option value="SUBMITTED">Submitted</option>
                <option value="SHORTLISTED">Shortlisted</option>
                <option value="ACCEPTED">Accepted</option>
                <option value="REJECTED">Rejected</option>
                <option value="WITHDRAWN">Withdrawn</option>
              </select>
            </label>
            <span className="ml-auto text-xs text-slate-500">
              {applications.length} application{applications.length === 1 ? '' : 's'}
            </span>
          </div>
        </Card>

        {actionError ? <Alert tone="error">{actionError}</Alert> : null}
        {applicationsQuery.isError ? (
          <Alert tone="error">
            {applicationsQuery.error instanceof Error
              ? applicationsQuery.error.message
              : 'Unable to load applicants.'}
          </Alert>
        ) : null}

        {applicationsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading applicants…
          </div>
        ) : null}

        {!applicationsQuery.isPending && !applicationsQuery.isError && applications.length === 0 ? (
          <EmptyState
            icon={Inbox}
            title="No applicants"
            description="Applications will appear here once students apply to your open postings."
          />
        ) : null}

        {applications.length > 0 ? (
          <Card className="overflow-hidden p-0">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[820px] border-collapse text-left text-sm">
                <thead className="bg-slate-50 text-[11px] uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3 font-semibold">Student</th>
                    <th className="px-4 py-3 font-semibold">Position</th>
                    <th className="px-4 py-3 font-semibold">Applied</th>
                    <th className="px-4 py-3 font-semibold">Status</th>
                    <th className="px-4 py-3 text-right font-semibold">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {applications.map((application) => (
                    <tr key={application.id} className="align-top">
                      <td className="px-4 py-4">
                        <p className="font-semibold text-slate-900">{application.studentName}</p>
                        <p className="mt-0.5 text-xs text-slate-500">
                          {application.studentNumber}
                          {application.program ? ` · ${application.program}` : ''}
                        </p>
                      </td>
                      <td className="px-4 py-4 text-slate-700">{application.positionTitle}</td>
                      <td className="px-4 py-4 text-xs text-slate-600">
                        {formatDate(application.appliedAt)}
                      </td>
                      <td className="px-4 py-4">
                        <ApplicationStatusBadge status={application.status} />
                      </td>
                      <td className="px-4 py-4 text-right">
                        <Button
                          variant="secondary"
                          className="px-2.5 py-1.5 text-xs"
                          onClick={() => setSelected(application)}
                        >
                          <ListChecks className="size-3.5" aria-hidden="true" />
                          Review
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
        <DecisionDialog
          key={selected.id}
          application={selected}
          isSubmitting={decisionMutation.isPending}
          error={decisionMutation.error instanceof Error ? decisionMutation.error.message : null}
          onClose={() => {
            decisionMutation.reset()
            setSelected(null)
          }}
          onDecide={(status, notes) =>
            decisionMutation.mutate({ id: selected.id, status, notes })
          }
        />
      ) : null}
    </PortalShell>
  )
}

function DecisionDialog({
  application,
  isSubmitting,
  error,
  onClose,
  onDecide,
}: {
  application: CompanyApplication
  isSubmitting: boolean
  error: string | null
  onClose: () => void
  onDecide: (status: 'SHORTLISTED' | 'ACCEPTED' | 'REJECTED', notes: string) => void
}) {
  const [notes, setNotes] = useState(application.notes ?? '')
  const canShortlist = application.status === 'SUBMITTED'
  const canAccept = application.status === 'SHORTLISTED'
  const canDecide = canShortlist || canAccept || application.status === 'SUBMITTED'

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/45 p-4 py-10"
      role="presentation"
      onClick={onClose}
    >
      <div
        className="w-full max-w-2xl rounded-xl bg-white p-6 shadow-xl"
        role="dialog"
        aria-modal="true"
        aria-labelledby="applicant-title"
        onClick={(event) => event.stopPropagation()}
      >
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <h2 id="applicant-title" className="text-lg font-bold text-slate-900">
              {application.studentName}
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              {application.studentNumber} · {application.positionTitle}
            </p>
          </div>
          <ApplicationStatusBadge status={application.status} />
        </div>

        {error ? (
          <Alert tone="error" className="mt-4">
            {error}
          </Alert>
        ) : null}

        <dl className="mt-5 grid gap-3 rounded-lg bg-slate-50 p-4 text-xs sm:grid-cols-2">
          <div>
            <dt className="text-slate-400">Program</dt>
            <dd className="mt-0.5 font-medium text-slate-700">{application.program ?? '—'}</dd>
          </div>
          <div>
            <dt className="text-slate-400">Email</dt>
            <dd className="mt-0.5 font-medium text-slate-700">{application.email ?? '—'}</dd>
          </div>
          <div>
            <dt className="text-slate-400">Phone</dt>
            <dd className="mt-0.5 font-medium text-slate-700">{application.phone ?? '—'}</dd>
          </div>
          <div>
            <dt className="text-slate-400">Applied</dt>
            <dd className="mt-0.5 font-medium text-slate-700">{formatDate(application.appliedAt)}</dd>
          </div>
        </dl>

        {application.coverLetter ? (
          <div className="mt-5">
            <h3 className="text-sm font-semibold text-slate-700">Cover letter</h3>
            <p className="mt-1 whitespace-pre-line rounded-lg border border-slate-200 p-3 text-sm leading-relaxed text-slate-600">
              {application.coverLetter}
            </p>
          </div>
        ) : null}

        {canDecide ? (
          <div className="mt-5">
            <label htmlFor="decision-notes" className="text-sm font-semibold text-slate-700">
              Decision notes
            </label>
            <textarea
              id="decision-notes"
              value={notes}
              onChange={(event) => setNotes(event.target.value)}
              rows={3}
              maxLength={2000}
              placeholder="Optional context for the student."
              className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 shadow-sm focus:border-brand-600"
            />
          </div>
        ) : (
          <div className="mt-5 rounded-lg bg-slate-50 p-3 text-sm text-slate-600">
            This application is {application.status.toLowerCase()}. No further action is available.
            {application.notes ? (
              <p className="mt-2 text-xs">
                <span className="font-semibold">Notes:</span> {application.notes}
              </p>
            ) : null}
          </div>
        )}

        <div className="mt-6 flex flex-wrap justify-end gap-2">
          <Button variant="secondary" onClick={onClose} disabled={isSubmitting}>
            Close
          </Button>
          {canShortlist ? (
            <Button
              variant="secondary"
              className="border-amber-200 text-amber-800 hover:bg-amber-50"
              disabled={isSubmitting}
              onClick={() => onDecide('SHORTLISTED', notes)}
            >
              <ListChecks className="size-4" aria-hidden="true" />
              Shortlist
            </Button>
          ) : null}
          {canDecisionReject(application.status) ? (
            <Button
              variant="secondary"
              className="border-red-200 text-red-700 hover:bg-red-50"
              disabled={isSubmitting}
              onClick={() => onDecide('REJECTED', notes)}
            >
              <XCircle className="size-4" aria-hidden="true" />
              Reject
            </Button>
          ) : null}
          {canAccept ? (
            <Button disabled={isSubmitting} onClick={() => onDecide('ACCEPTED', notes)}>
              <CheckCircle2 className="size-4" aria-hidden="true" />
              {isSubmitting ? 'Saving…' : 'Accept'}
            </Button>
          ) : null}
        </div>
      </div>
    </div>
  )
}

function canDecisionReject(status: ApplicationStatus): boolean {
  return status === 'SUBMITTED' || status === 'SHORTLISTED'
}
