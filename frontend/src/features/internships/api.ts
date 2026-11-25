import type {
  Internship,
  InternshipInput,
  InternshipStatus,
  PageResponse,
} from '@/features/internships/types'
import { apiFetch } from '@/shared/lib/http'

export function searchOpenInternships(
  query: string,
  page = 0,
  size = 12,
): Promise<PageResponse<Internship>> {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (query.trim()) params.set('q', query.trim())
  return apiFetch<PageResponse<Internship>>(`/student/internships?${params.toString()}`)
}

export function getCompanyInternships(): Promise<Internship[]> {
  return apiFetch<Internship[]>('/company/internships')
}

export function createInternship(input: InternshipInput): Promise<Internship> {
  return apiFetch<Internship>('/company/internships', { method: 'POST', body: input })
}

export function updateInternship(id: number, input: InternshipInput): Promise<Internship> {
  return apiFetch<Internship>(`/company/internships/${id}`, { method: 'PUT', body: input })
}

export function changeInternshipStatus(
  id: number,
  status: InternshipStatus,
): Promise<Internship> {
  return apiFetch<Internship>(`/company/internships/${id}/status`, {
    method: 'PATCH',
    body: { status },
  })
}

export function deleteInternship(id: number): Promise<void> {
  return apiFetch<void>(`/company/internships/${id}`, { method: 'DELETE' })
}
