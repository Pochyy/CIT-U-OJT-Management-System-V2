import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CheckCircle2, ClipboardCheck, XCircle } from 'lucide-react'
import { useState } from 'react'

import {
  getCompletionStatus,
  signOffCompletion,
  type CompletionSignoffInput,
  type CompletionStatus,
} from '@/features/completion/api'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Spinner } from '@/shared/ui/Spinner'
import { Textarea } from '@/shared/ui/Textarea'

function ChecklistRow({
  label,
  complete,
  detail,
}: {
  label: string
  complete: boolean
  detail?: string
}) {
  return (
    <div className="flex items-start justify-between gap-3 rounded-lg border border-slate-200 px-3 py-2.5">
      <div className="flex items-start gap-2">
        {complete ? (
          <CheckCircle2 className="mt-0.5 size-4 shrink-0 text-emerald-600" aria-hidden="true" />
        ) : (
          <XCircle className="mt-0.5 size-4 shrink-0 text-rose-500" aria-hidden="true" />
        )}
        <div>
          <p className="text-sm font-medium text-slate-800">{label}</p>
          {detail ? <p className="text-xs text-slate-500">{detail}</p> : null}
        </div>
      </div>
      <Badge tone={complete ? 'success' : 'warning'}>{complete ? 'Complete' : 'Pending'}</Badge>
    </div>
  )
}

function SignoffForm({ studentId, status }: { studentId: number; status: CompletionStatus }) {
  const queryClient = useQueryClient()
  const [exitInterview, setExitInterview] = useState(status.exitInterviewComplete)
  const [clearance, setClearance] = useState(status.clearanceComplete)
  const [notes, setNotes] = useState(status.notes ?? '')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const mutation = useMutation({
    mutationFn: (input: CompletionSignoffInput) => signOffCompletion(studentId, input),
    onSuccess: async () => {
      setMessage('Completion checklist saved.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['completion', studentId] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const preregister = status.documentsVerified && status.hoursComplete && status.evaluationsComplete

  return (
    <div className="mt-4 space-y-3">
      {message ? <Alert tone="success">{message}</Alert> : null}
      {error ? <Alert tone="error">{error}</Alert> : null}

      <label className="flex items-start gap-3 rounded-lg border border-slate-200 px-3 py-2.5">
        <input
          type="checkbox"
          className="mt-1 size-4 rounded border-slate-300 text-brand-700"
          checked={exitInterview}
          onChange={(event) => setExitInterview(event.target.checked)}
        />
        <span>
          <span className="block text-sm font-medium text-slate-800">Exit interview completed</span>
          <span className="block text-xs text-slate-500">
            Confirm the student attended the exit interview with the OJT office.
          </span>
        </span>
      </label>

      <label className="flex items-start gap-3 rounded-lg border border-slate-200 px-3 py-2.5">
        <input
          type="checkbox"
          className="mt-1 size-4 rounded border-slate-300 text-brand-700"
          checked={clearance}
          onChange={(event) => setClearance(event.target.checked)}
        />
        <span>
          <span className="block text-sm font-medium text-slate-800">Clearance completed</span>
          <span className="block text-xs text-slate-500">
            Confirm the student returned all company and school property.
          </span>
        </span>
      </label>

      <Textarea
        label="Sign-off notes (optional)"
        value={notes}
        onChange={(event) => setNotes(event.target.value)}
        placeholder="Anything the next coordinator should know"
      />

      <Button
        fullWidth
        disabled={mutation.isPending || !preregister}
        onClick={() =>
          mutation.mutate({
            exitInterviewComplete: exitInterview,
            clearanceComplete: clearance,
            notes: notes || undefined,
          })
        }
      >
        {mutation.isPending ? 'Saving…' : 'Save completion checklist'}
      </Button>
      {!preregister ? (
        <p className="text-xs text-slate-500">
          The checklist can be saved once documents, hours, and all three evaluations are complete.
        </p>
      ) : null}
    </div>
  )
}

export function CoordinatorCompletionPanel({ studentId }: { studentId: number }) {
  const statusQuery = useQuery({
    queryKey: ['completion', studentId],
    queryFn: () => getCompletionStatus(studentId),
    enabled: Number.isFinite(studentId),
  })

  return (
    <Card>
      <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
        <ClipboardCheck className="size-5 text-brand-700" aria-hidden="true" />
        Completion checklist
      </h2>
      <p className="mt-1 text-sm text-slate-500">
        Certificate issuance unlocks after every requirement is complete.
      </p>

      {statusQuery.isError ? (
        <Alert tone="error" className="mt-4">
          {statusQuery.error instanceof Error
            ? statusQuery.error.message
            : 'Unable to load the completion checklist.'}
        </Alert>
      ) : null}
      {statusQuery.isPending ? (
        <div className="mt-4 flex items-center gap-3 text-sm text-slate-500">
          <Spinner />
          Loading checklist…
        </div>
      ) : null}

      {statusQuery.data ? (
        <>
          <div className="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-lg bg-slate-50 px-3 py-2.5">
            <div>
              <p className="text-sm font-semibold text-slate-800">{statusQuery.data.studentName}</p>
              <p className="text-xs text-slate-500">
                {statusQuery.data.positionTitle} · {statusQuery.data.companyName}
              </p>
            </div>
            <Badge tone={statusQuery.data.signedOff ? 'success' : 'warning'}>
              {statusQuery.data.signedOff ? 'Signed off' : 'Not signed off'}
            </Badge>
          </div>

          <div className="mt-3 space-y-2">
            <ChecklistRow label="Required documents verified" complete={statusQuery.data.documentsVerified} />
            <ChecklistRow
              label="Required hours completed"
              complete={statusQuery.data.hoursComplete}
              detail={`${statusQuery.data.completedHours} / ${statusQuery.data.requiredHours} hours`}
            />
            <ChecklistRow
              label="All three evaluations submitted"
              complete={statusQuery.data.evaluationsComplete}
              detail={`Student ${statusQuery.data.studentEvaluation ? '✓' : '—'} · Supervisor ${
                statusQuery.data.supervisorEvaluation ? '✓' : '—'
              } · Coordinator ${statusQuery.data.coordinatorEvaluation ? '✓' : '—'}`}
            />
            <ChecklistRow
              label="Exit interview"
              complete={statusQuery.data.exitInterviewComplete}
            />
            <ChecklistRow label="Clearance" complete={statusQuery.data.clearanceComplete} />
          </div>

          {statusQuery.data.signedOff ? (
            <Alert tone="success" className="mt-4" title="Completion signed off">
              Signed off {statusQuery.data.signedOffBy ? `by ${statusQuery.data.signedOffBy}` : ''} on{' '}
              {statusQuery.data.signedOffAt
                ? new Date(statusQuery.data.signedOffAt).toLocaleDateString()
                : 'record'}
              . The coordinator certificate registry can now issue the certificate.
            </Alert>
          ) : null}

          <SignoffForm
            key={`${statusQuery.data.exitInterviewComplete}-${statusQuery.data.clearanceComplete}-${statusQuery.data.signedOffAt ?? 'draft'}`}
            studentId={studentId}
            status={statusQuery.data}
          />
        </>
      ) : null}
    </Card>
  )
}
