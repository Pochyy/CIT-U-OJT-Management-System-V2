import type {
  ApplicationStatus,
  CompanyApplication,
  StudentApplication,
} from '@/features/applications/types'
import { apiFetch } from '@/shared/lib/http'

export function getMyApplications(): Promise<StudentApplication[]> {
  return apiFetch<StudentApplication[]>('/student/applications')
}

export function applyToInternship(
  internshipId: number,
  coverLetter: string,
): Promise<StudentApplication> {
  return apiFetch<StudentApplication>('/student/applications', {
    method: 'POST',
    body: { internshipId, coverLetter: coverLetter || undefined },
  })
}

export function withdrawApplication(id: number): Promise<StudentApplication> {
  return apiFetch<StudentApplication>(`/student/applications/${id}/withdraw`, {
    method: 'POST',
  })
}

export function getCompanyApplications(status?: ApplicationStatus | 'ALL'): Promise<CompanyApplication[]> {
  const query = status && status !== 'ALL' ? `?status=${status}` : ''
  return apiFetch<CompanyApplication[]>(`/company/applications${query}`)
}

export function decideApplication(
  id: number,
  status: 'SHORTLISTED' | 'ACCEPTED' | 'REJECTED',
  notes: string,
): Promise<CompanyApplication> {
  return apiFetch<CompanyApplication>(`/company/applications/${id}/decision`, {
    method: 'POST',
    body: { status, notes: notes || undefined },
  })
}
