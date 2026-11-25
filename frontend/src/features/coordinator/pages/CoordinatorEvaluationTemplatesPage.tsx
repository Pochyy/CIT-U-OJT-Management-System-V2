import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'

import { PortalShell } from '@/features/dashboard/PortalShell'
import {
  activateEvaluationTemplate,
  createEvaluationTemplate,
  getEvaluationTemplates,
  type EvaluationRole,
  type EvaluationTemplateInput,
} from '@/features/evaluations/api'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Input } from '@/shared/ui/Input'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'

const EMPTY_CRITERION = { label: '', description: '', maxScore: 5, weight: 1, displayOrder: 0 }

export function CoordinatorEvaluationTemplatesPage() {
  const queryClient = useQueryClient()
  const [name, setName] = useState('')
  const [role, setRole] = useState<EvaluationRole>('SUPERVISOR')
  const [criteria, setCriteria] = useState([{ ...EMPTY_CRITERION }])
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const templatesQuery = useQuery({
    queryKey: ['evaluation-templates'],
    queryFn: getEvaluationTemplates,
  })

  const createMutation = useMutation({
    mutationFn: (input: EvaluationTemplateInput) => createEvaluationTemplate(input),
    onSuccess: async () => {
      setMessage('Evaluation template created.')
      setError(null)
      setName('')
      setCriteria([{ ...EMPTY_CRITERION }])
      await queryClient.invalidateQueries({ queryKey: ['evaluation-templates'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const activateMutation = useMutation({
    mutationFn: activateEvaluationTemplate,
    onSuccess: async () => {
      setMessage('Template activated.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['evaluation-templates'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  const templates = templatesQuery.data ?? []

  return (
    <PortalShell
      title="Evaluation templates"
      description="Define the active rubrics used by students, company supervisors, and coordinators."
    >
      <div className="grid gap-5 lg:grid-cols-[1.1fr_1fr]">
        <div className="space-y-4">
          {message ? <Alert tone="success">{message}</Alert> : null}
          {error ? <Alert tone="error">{error}</Alert> : null}
          {templatesQuery.isError ? <Alert tone="error">Unable to load templates.</Alert> : null}
          {templatesQuery.isPending ? <Spinner /> : null}
          {templates.map((template) => (
            <Card key={template.id}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <h2 className="text-lg font-bold text-slate-900">{template.name}</h2>
                    {template.active ? <Badge tone="success">Active</Badge> : null}
                  </div>
                  <p className="mt-1 text-sm text-slate-500">{template.role} rubric</p>
                </div>
                {!template.active ? (
                  <Button
                    variant="secondary"
                    onClick={() => activateMutation.mutate(template.id)}
                    disabled={activateMutation.isPending}
                  >
                    Activate
                  </Button>
                ) : null}
              </div>
              <ul className="mt-4 space-y-2">
                {template.criteria.map((criterion) => (
                  <li key={criterion.id} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
                    <span className="font-medium text-slate-800">{criterion.label}</span>
                    <span className="ml-2 text-xs text-slate-500">
                      max {criterion.maxScore} · weight {criterion.weight}
                    </span>
                  </li>
                ))}
              </ul>
            </Card>
          ))}
        </div>

        <Card>
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            <Plus className="size-5 text-brand-700" aria-hidden="true" />
            Create template
          </h2>
          <form
            className="mt-4 space-y-4"
            onSubmit={(event) => {
              event.preventDefault()
              createMutation.mutate({
                name,
                role,
                active: true,
                criteria: criteria.map((criterion, index) => ({
                  ...criterion,
                  displayOrder: index,
                })),
              })
            }}
          >
            <Input label="Template name" value={name} onChange={(event) => setName(event.target.value)} required />
            <Select
              label="Role"
              value={role}
              onChange={(event) => setRole(event.target.value as EvaluationRole)}
            >
              <option value="STUDENT">Student self-evaluation</option>
              <option value="SUPERVISOR">Company supervisor evaluation</option>
              <option value="COORDINATOR">Coordinator evaluation</option>
            </Select>

            <div className="space-y-3">
              {criteria.map((criterion, index) => (
                <div key={index} className="rounded-lg border border-slate-200 p-3">
                  <div className="flex items-center justify-between gap-2">
                    <p className="text-sm font-semibold text-slate-700">Criterion {index + 1}</p>
                    {criteria.length > 1 ? (
                      <Button
                        variant="secondary"
                        className="px-2 py-1 text-xs"
                        onClick={() => setCriteria(criteria.filter((_, i) => i !== index))}
                      >
                        <Trash2 className="size-3.5" aria-hidden="true" />
                      </Button>
                    ) : null}
                  </div>
                  <div className="mt-2 space-y-2">
                    <Input
                      label="Label"
                      value={criterion.label}
                      onChange={(event) => {
                        const next = [...criteria]
                        next[index] = { ...next[index], label: event.target.value }
                        setCriteria(next)
                      }}
                      required
                    />
                    <div className="grid grid-cols-2 gap-2">
                      <Input
                        label="Max score"
                        type="number"
                        min={1}
                        step={0.5}
                        value={criterion.maxScore}
                        onChange={(event) => {
                          const next = [...criteria]
                          next[index] = { ...next[index], maxScore: Number(event.target.value) }
                          setCriteria(next)
                        }}
                      />
                      <Input
                        label="Weight"
                        type="number"
                        min={0.1}
                        step={0.1}
                        value={criterion.weight}
                        onChange={(event) => {
                          const next = [...criteria]
                          next[index] = { ...next[index], weight: Number(event.target.value) }
                          setCriteria(next)
                        }}
                      />
                    </div>
                  </div>
                </div>
              ))}
            </div>

            <Button
              variant="secondary"
              fullWidth
              onClick={() => setCriteria([...criteria, { ...EMPTY_CRITERION }])}
            >
              Add criterion
            </Button>
            <Button type="submit" fullWidth disabled={createMutation.isPending}>
              {createMutation.isPending ? 'Creating…' : 'Create template'}
            </Button>
          </form>
        </Card>
      </div>
    </PortalShell>
  )
}
