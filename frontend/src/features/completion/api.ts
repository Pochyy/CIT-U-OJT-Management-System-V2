import { apiFetch } from '@/shared/lib/http'

export interface CompletionStatus {
  applicationId: number
  studentId: number
  studentName: string
  studentNumber: string
  positionTitle: string
  companyName: string
  documentsVerified: boolean
  hoursComplete: boolean
  evaluationsComplete: boolean
  studentEvaluation: boolean
  supervisorEvaluation: boolean
  coordinatorEvaluation: boolean
  exitInterviewComplete: boolean
  clearanceComplete: boolean
  signedOff: boolean
  completedHours: number
  requiredHours: number
  signedOffAt: string | null
  signedOffBy: string | null
  notes: string | null
}

export interface CompletionSignoffInput {
  exitInterviewComplete: boolean
  clearanceComplete: boolean
  notes?: string
}

export function getCompletionStatus(studentId: number): Promise<CompletionStatus> {
  return apiFetch(`/coordinator/students/${studentId}/completion`)
}

export function signOffCompletion(
  studentId: number,
  input: CompletionSignoffInput,
): Promise<CompletionStatus> {
  return apiFetch(`/coordinator/students/${studentId}/completion/signoff`, {
    method: 'POST',
    body: input,
  })
}
