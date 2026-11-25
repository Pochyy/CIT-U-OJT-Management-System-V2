import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ClipboardCheck } from 'lucide-react'
import { useState } from 'react'

import {
  getCoordinatorEvaluationForm,
  submitCoordinatorEvaluation,
  type EvaluationSubmitInput,
} from '@/features/evaluations/api'
import { EvaluationFormCard } from '@/features/evaluations/components/EvaluationFormCard'
import { Alert } from '@/shared/ui/Alert'
import { Spinner } from '@/shared/ui/Spinner'

export function CoordinatorEvaluationPanel({ applicationId }: { applicationId: number }) {
  const queryClient = useQueryClient()
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const formQuery = useQuery({
    queryKey: ['evaluations', 'coordinator', 'form', applicationId],
    queryFn: () => getCoordinatorEvaluationForm(applicationId),
    enabled: Number.isFinite(applicationId),
  })

  const submitMutation = useMutation({
    mutationFn: (input: EvaluationSubmitInput) =>
      submitCoordinatorEvaluation(applicationId, input),
    onSuccess: async () => {
      setMessage('Coordinator evaluation submitted.')
      setError(null)
      await queryClient.invalidateQueries({
        queryKey: ['evaluations', 'coordinator', 'form', applicationId],
      })
      await queryClient.invalidateQueries({ queryKey: ['completion'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  return (
    <div className="space-y-3">
      <div>
        <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
          <ClipboardCheck className="size-5 text-brand-700" aria-hidden="true" />
          Coordinator evaluation
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Submit the coordinator rubric to complete the evaluation requirement.
        </p>
      </div>

      {formQuery.isError ? (
        <Alert tone="error">
          {formQuery.error instanceof Error
            ? formQuery.error.message
            : 'Unable to load the coordinator evaluation.'}
        </Alert>
      ) : null}
      {formQuery.isPending ? (
        <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
          <Spinner />
          Loading evaluation…
        </div>
      ) : null}
      {formQuery.data ? (
        <EvaluationFormCard
          form={formQuery.data}
          onSubmit={(input) => submitMutation.mutate(input)}
          submitting={submitMutation.isPending}
          message={message}
          error={error}
        />
      ) : null}
    </div>
  )
}
