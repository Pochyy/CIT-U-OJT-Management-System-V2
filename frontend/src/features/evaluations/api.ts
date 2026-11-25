import { apiFetch } from '@/shared/lib/http'

export type EvaluationRole = 'STUDENT' | 'SUPERVISOR' | 'COORDINATOR'

export interface EvaluationCriterion {
  id: number
  label: string
  description: string | null
  maxScore: number
  weight: number
  displayOrder: number
}

export interface EvaluationTemplate {
  id: number
  name: string
  role: EvaluationRole
  active: boolean
  criteria: EvaluationCriterion[]
  createdAt: string
}

export interface EvaluationScore {
  criterionId: number
  label: string
  score: number
  maxScore: number
  comment: string | null
}

export interface Evaluation {
  id: number
  applicationId: number
  studentId: number
  studentName: string
  studentNumber: string
  evaluatorRole: EvaluationRole
  templateName: string
  status: string
  totalScore: number
  comments: string | null
  submittedAt: string
  scores: EvaluationScore[]
}

export interface EvaluationForm {
  template: EvaluationTemplate | null
  evaluation: Evaluation | null
}

export interface EvaluationSubmitInput {
  templateId: number
  comments?: string
  scores: Array<{ criterionId: number; score: number; comment?: string }>
}

export interface EvaluationTemplateInput {
  name: string
  role: EvaluationRole
  active: boolean
  criteria: Array<{
    label: string
    description?: string
    maxScore: number
    weight: number
    displayOrder: number
  }>
}

export function getStudentEvaluationForm(): Promise<EvaluationForm> {
  return apiFetch('/student/evaluations/form')
}

export function submitStudentEvaluation(input: EvaluationSubmitInput): Promise<Evaluation> {
  return apiFetch('/student/evaluations', { method: 'POST', body: input })
}

export function getStudentEvaluations(): Promise<Evaluation[]> {
  return apiFetch('/student/evaluations')
}

export function getCompanyEvaluationForm(applicationId: number): Promise<EvaluationForm> {
  return apiFetch(`/company/evaluations/form?applicationId=${applicationId}`)
}

export function submitCompanyEvaluation(
  applicationId: number,
  input: EvaluationSubmitInput,
): Promise<Evaluation> {
  return apiFetch(`/company/evaluations?applicationId=${applicationId}`, {
    method: 'POST',
    body: input,
  })
}

export function getCompanyEvaluations(): Promise<Evaluation[]> {
  return apiFetch('/company/evaluations')
}

export function getEvaluationTemplates(): Promise<EvaluationTemplate[]> {
  return apiFetch('/coordinator/evaluation-templates')
}

export function createEvaluationTemplate(
  input: EvaluationTemplateInput,
): Promise<EvaluationTemplate> {
  return apiFetch('/coordinator/evaluation-templates', { method: 'POST', body: input })
}

export function activateEvaluationTemplate(id: number): Promise<EvaluationTemplate> {
  return apiFetch(`/coordinator/evaluation-templates/${id}/activate`, { method: 'POST' })
}

export function getCoordinatorEvaluationForm(applicationId: number): Promise<EvaluationForm> {
  return apiFetch(`/coordinator/evaluations/${applicationId}/form`)
}

export function submitCoordinatorEvaluation(
  applicationId: number,
  input: EvaluationSubmitInput,
): Promise<Evaluation> {
  return apiFetch(`/coordinator/evaluations/${applicationId}`, {
    method: 'POST',
    body: input,
  })
}

export function getApplicationEvaluations(applicationId: number): Promise<Evaluation[]> {
  return apiFetch(`/coordinator/evaluations/${applicationId}`)
}
