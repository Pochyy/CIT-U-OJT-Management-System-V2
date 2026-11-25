import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ClipboardCheck } from 'lucide-react'
import { useState } from 'react'

import { getCompanyApplications } from '@/features/applications/api'
import { PortalShell } from '@/features/dashboard/PortalShell'
import {
  getCompanyEvaluationForm,
  submitCompanyEvaluation,
  type EvaluationSubmitInput,
} from '@/features/evaluations/api'
import { EvaluationFormCard } from '@/features/evaluations/components/EvaluationFormCard'
import { Alert } from '@/shared/ui/Alert'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'

export function CompanyEvaluationsPage() {
  const queryClient = useQueryClient()
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const applicationsQuery = useQuery({
    queryKey: ['applications', 'company', 'ACCEPTED'],
    queryFn: () => getCompanyApplications('ACCEPTED'),
  })
  const applications = applicationsQuery.data ?? []
  const effectiveId = selectedId ?? applications[0]?.id ?? null

  const formQuery = useQuery({
    queryKey: ['evaluations', 'company', 'form', effectiveId],
    queryFn: () => getCompanyEvaluationForm(effectiveId!),
    enabled: effectiveId != null,
  })

  const submitMutation = useMutation({
    mutationFn: (input: EvaluationSubmitInput) =>
      submitCompanyEvaluation(effectiveId!, input),
    onSuccess: async () => {
      setMessage('Supervisor evaluation submitted.')
      setError(null)
      await queryClient.invalidateQueries({
        queryKey: ['evaluations', 'company', 'form', effectiveId],
      })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  return (
    <PortalShell
      title="Evaluations"
      description="Evaluate accepted interns on the active supervisor rubric. The coordinator uses this for completion sign-off."
    >
      <div className="space-y-5">
        {applicationsQuery.isError ? (
          <Alert tone="error">Unable to load accepted placements.</Alert>
        ) : null}
        {applicationsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading placements…
          </div>
        ) : null}
        {!applicationsQuery.isPending && applications.length === 0 ? (
          <EmptyState
            icon={ClipboardCheck}
            title="No accepted interns"
            description="Evaluations become available after you accept a student application."
          />
        ) : null}

        {applications.length > 0 ? (
          <Card>
            <Select
              label="Accepted placement"
              value={String(effectiveId ?? '')}
              onChange={(event) => {
                setSelectedId(Number(event.target.value))
                setMessage(null)
                setError(null)
              }}
            >
              {applications.map((application) => (
                <option key={application.id} value={application.id}>
                  {application.studentName} · {application.positionTitle}
                </option>
              ))}
            </Select>
          </Card>
        ) : null}

        {formQuery.isError ? (
          <Alert tone="error">
            {formQuery.error instanceof Error
              ? formQuery.error.message
              : 'Unable to load the evaluation.'}
          </Alert>
        ) : null}
        {formQuery.isPending && effectiveId ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading evaluation…
          </div>
        ) : null}
        {formQuery.data ? (
          <EvaluationFormCard
            key={effectiveId}
            form={formQuery.data}
            onSubmit={(input) => submitMutation.mutate(input)}
            submitting={submitMutation.isPending}
            message={message}
            error={error}
          />
        ) : null}
      </div>
    </PortalShell>
  )
}
