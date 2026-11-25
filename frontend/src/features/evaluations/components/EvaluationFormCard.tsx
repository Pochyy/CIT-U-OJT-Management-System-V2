import { useState } from 'react'

import type { EvaluationForm, EvaluationSubmitInput } from '@/features/evaluations/api'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Input } from '@/shared/ui/Input'
import { Textarea } from '@/shared/ui/Textarea'

export function EvaluationFormCard({
  form,
  onSubmit,
  submitting,
  message,
  error,
}: {
  form: EvaluationForm
  onSubmit: (input: EvaluationSubmitInput) => void
  submitting: boolean
  message?: string | null
  error?: string | null
}) {
  const [comments, setComments] = useState('')
  const [scores, setScores] = useState<Record<number, string>>({})
  const [criterionComments, setCriterionComments] = useState<Record<number, string>>({})

  if (form.evaluation) {
    return (
      <Card>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Evaluation submitted</h2>
            <p className="mt-1 text-sm text-slate-500">{form.evaluation.templateName}</p>
          </div>
          <Badge tone="success">{form.evaluation.totalScore}%</Badge>
        </div>
        {form.evaluation.comments ? (
          <p className="mt-4 rounded-lg bg-slate-50 p-3 text-sm text-slate-600">
            {form.evaluation.comments}
          </p>
        ) : null}
        <div className="mt-4 space-y-2">
          {form.evaluation.scores.map((score) => (
            <div
              key={score.criterionId}
              className="flex items-start justify-between gap-3 rounded-lg border border-slate-200 px-3 py-2"
            >
              <div>
                <p className="text-sm font-medium text-slate-800">{score.label}</p>
                {score.comment ? <p className="text-xs text-slate-500">{score.comment}</p> : null}
              </div>
              <p className="text-sm font-semibold text-slate-700">
                {score.score} / {score.maxScore}
              </p>
            </div>
          ))}
        </div>
      </Card>
    )
  }

  if (!form.template) {
    return (
      <Alert tone="info">
        No active evaluation template is configured for this role yet. Ask the OJT coordinator to
        publish one.
      </Alert>
    )
  }

  const template = form.template

  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-slate-900">{template.name}</h2>
          <p className="mt-1 text-sm text-slate-500">
            Rate each criterion from 0 to its maximum score.
          </p>
        </div>
        <Badge tone="brand">{template.role}</Badge>
      </div>

      {message ? <Alert tone="success" className="mt-4">{message}</Alert> : null}
      {error ? <Alert tone="error" className="mt-4">{error}</Alert> : null}

      <form
        className="mt-4 space-y-4"
        onSubmit={(event) => {
          event.preventDefault()
          onSubmit({
            templateId: template.id,
            comments: comments || undefined,
            scores: template.criteria.map((criterion) => ({
              criterionId: criterion.id,
              score: Number(scores[criterion.id] ?? 0),
              comment: criterionComments[criterion.id] || undefined,
            })),
          })
        }}
      >
        {template.criteria.map((criterion) => (
          <div key={criterion.id} className="rounded-lg border border-slate-200 p-4">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <p className="text-sm font-semibold text-slate-800">{criterion.label}</p>
                {criterion.description ? (
                  <p className="mt-1 text-xs text-slate-500">{criterion.description}</p>
                ) : null}
              </div>
              <Badge tone="neutral">Max {criterion.maxScore}</Badge>
            </div>
            <div className="mt-3 grid gap-3 sm:grid-cols-[140px_1fr]">
              <Input
                label="Score"
                type="number"
                min={0}
                max={criterion.maxScore}
                step={0.5}
                value={scores[criterion.id] ?? ''}
                onChange={(event) =>
                  setScores({ ...scores, [criterion.id]: event.target.value })
                }
                required
              />
              <Input
                label="Comment (optional)"
                value={criterionComments[criterion.id] ?? ''}
                onChange={(event) =>
                  setCriterionComments({ ...criterionComments, [criterion.id]: event.target.value })
                }
              />
            </div>
          </div>
        ))}

        <Textarea
          label="Overall comments (optional)"
          value={comments}
          onChange={(event) => setComments(event.target.value)}
        />
        <Button type="submit" disabled={submitting}>
          {submitting ? 'Submitting…' : 'Submit evaluation'}
        </Button>
      </form>
    </Card>
  )
}
