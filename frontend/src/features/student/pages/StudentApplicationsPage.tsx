import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { FileText } from 'lucide-react'
import { useState } from 'react'

import { getMyApplications, withdrawApplication } from '@/features/applications/api'
import { ApplicationStatusBadge } from '@/features/applications/components/StatusBadges'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function StudentApplicationsPage() {
  const queryClient = useQueryClient()
  const [actionError, setActionError] = useState<string | null>(null)

  const applicationsQuery = useQuery({
    queryKey: ['applications', 'mine'],
    queryFn: getMyApplications,
  })

  const withdrawMutation = useMutation({
    mutationFn: withdrawApplication,
    onSuccess: async () => {
      setActionError(null)
      await queryClient.invalidateQueries({ queryKey: ['applications', 'mine'] })
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const applications = applicationsQuery.data ?? []

  return (
    <PortalShell
      title="My applications"
      description="Track every internship application, its current state, and the company's notes."
    >
      <div className="space-y-4">
        {actionError ? <Alert tone="error">{actionError}</Alert> : null}
        {applicationsQuery.isError ? (
          <Alert tone="error">
            {applicationsQuery.error instanceof Error
              ? applicationsQuery.error.message
              : 'Unable to load your applications.'}
          </Alert>
        ) : null}

        {applicationsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading applications…
          </div>
        ) : null}

        {!applicationsQuery.isPending && !applicationsQuery.isError && applications.length === 0 ? (
          <EmptyState
            icon={FileText}
            title="No applications yet"
            description="Browse internship opportunities and submit your first application."
          />
        ) : null}

        {applications.map((application) => {
          const canWithdraw =
            application.status === 'SUBMITTED' || application.status === 'SHORTLISTED'
          return (
            <Card key={application.id}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="text-base font-bold text-slate-900">
                    {application.positionTitle}
                  </h2>
                  <p className="mt-0.5 text-sm font-medium text-brand-800">
                    {application.companyName}
                  </p>
                </div>
                <ApplicationStatusBadge status={application.status} />
              </div>

              <dl className="mt-4 grid gap-3 border-t border-slate-100 pt-4 text-xs sm:grid-cols-3">
                <div>
                  <dt className="text-slate-400">Applied</dt>
                  <dd className="mt-0.5 font-medium text-slate-700">
                    {formatDate(application.appliedAt)}
                  </dd>
                </div>
                <div>
                  <dt className="text-slate-400">Decision</dt>
                  <dd className="mt-0.5 font-medium text-slate-700">
                    {formatDate(application.decidedAt)}
                  </dd>
                </div>
                <div>
                  <dt className="text-slate-400">Application ID</dt>
                  <dd className="mt-0.5 font-mono text-slate-700">#{application.id}</dd>
                </div>
              </dl>

              {application.notes ? (
                <p className="mt-4 rounded-lg bg-slate-50 px-3 py-2 text-xs leading-relaxed text-slate-700">
                  <span className="font-semibold">Company note:</span> {application.notes}
                </p>
              ) : null}

              {application.coverLetter ? (
                <details className="mt-3 text-xs text-slate-600">
                  <summary className="cursor-pointer font-semibold text-slate-700">
                    Cover letter
                  </summary>
                  <p className="mt-2 whitespace-pre-line rounded-lg bg-slate-50 px-3 py-2 leading-relaxed">
                    {application.coverLetter}
                  </p>
                </details>
              ) : null}

              {canWithdraw ? (
                <div className="mt-4 flex justify-end">
                  <Button
                    variant="secondary"
                    className="border-red-200 text-red-700 hover:bg-red-50"
                    disabled={withdrawMutation.isPending}
                    onClick={() => withdrawMutation.mutate(application.id)}
                  >
                    {withdrawMutation.isPending ? 'Withdrawing…' : 'Withdraw application'}
                  </Button>
                </div>
              ) : null}
            </Card>
          )
        })}
      </div>
    </PortalShell>
  )
}
