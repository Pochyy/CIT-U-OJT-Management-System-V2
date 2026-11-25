import { apiFetch } from '@/shared/lib/http'

export type TermSemester = 'FIRST' | 'SECOND' | 'SUMMER'

export interface AcademicTerm {
  id: number
  name: string
  schoolYear: string
  semester: TermSemester
  startDate: string
  endDate: string
  requiredHours: number
  active: boolean
  createdAt: string
}

export interface AcademicTermInput {
  name: string
  schoolYear: string
  semester: TermSemester
  startDate: string
  endDate: string
  requiredHours: number
  active: boolean
}

export interface Enrollment {
  id: number
  studentId: number
  studentName: string
  studentNumber: string
  termId: number
  termName: string
  requiredHours: number
  status: 'PENDING' | 'ACTIVE' | 'COMPLETED' | 'WITHDRAWN'
  enrolledAt: string
  approvedAt: string | null
  notes: string | null
}

export function getTerms(): Promise<AcademicTerm[]> {
  return apiFetch('/coordinator/terms')
}

export function createTerm(input: AcademicTermInput): Promise<AcademicTerm> {
  return apiFetch('/coordinator/terms', { method: 'POST', body: input })
}

export function activateTerm(id: number): Promise<AcademicTerm> {
  return apiFetch(`/coordinator/terms/${id}/activate`, { method: 'POST' })
}

export function getTermEnrollments(termId: number): Promise<Enrollment[]> {
  return apiFetch(`/coordinator/terms/${termId}/enrollments`)
}

export function enrollStudent(
  termId: number,
  input: { studentId: number; requiredHours?: number; status?: string; notes?: string },
): Promise<Enrollment> {
  return apiFetch(`/coordinator/terms/${termId}/enrollments`, { method: 'POST', body: input })
}
