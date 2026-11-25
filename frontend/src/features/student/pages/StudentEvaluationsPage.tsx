import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'

import { PortalShell } from '@/features/dashboard/PortalShell'
import {
  getStudentEvaluationForm,
  submitStudentEvaluation,
  type EvaluationSubmitInput,
} from '@/features/evaluations/api'
import { EvaluationFormCard } from '@/features/evaluations/components/EvaluationFormCard'
import { Alert } from '@/shared/ui/Alert'
import { Spinner } from '@/shared/ui/Spinner'

export function StudentEvaluationsPage() {
  const queryClient = useQueryClient()
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const formQuery = useQuery({
    queryKey: ['evaluations', 'student', 'form'],
    queryFn: getStudentEvaluationForm,
  })

  const submitMutation = useMutation({
    mutationFn: (input: EvaluationSubmitInput) => submitStudentEvaluation(input),
    onSuccess: async () => {
      setMessage('Self-evaluation submitted.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['evaluations', 'student', 'form'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  return (
    <PortalShell
      title="Self-evaluation"
      description="Reflect on your OJT performance. Your coordinator uses this alongside the supervisor and coordinator evaluations."
    >
      <div className="space-y-5">
        {formQuery.isError ? (
          <Alert tone="error">
            {formQuery.error instanceof Error
              ? formQuery.error.message
              : 'Unable to load your evaluation.'}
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
    </PortalShell>
  )
}
