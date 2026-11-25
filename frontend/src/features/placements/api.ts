import { apiFetch } from '@/shared/lib/http'

export interface CompanySupervisor {
  id: number
  firstName: string
  lastName: string
  email: string
  phone: string | null
  position: string | null
  createdAt: string
}

export interface CompanySupervisorInput {
  firstName: string
  lastName: string
  email: string
  phone?: string
  position?: string
}

export type PlacementStatus = 'ACTIVE' | 'COMPLETED' | 'TERMINATED'
export type MoaStatus = 'VALID' | 'EXPIRED' | 'NOT_STARTED' | 'NOT_SET'

export interface Placement {
  id: number
  applicationId: number
  studentId: number
  studentName: string
  studentNumber: string
  positionTitle: string
  companyName: string
  termId: number | null
  termName: string | null
  supervisorId: number | null
  supervisorName: string | null
  startDate: string
  endDate: string | null
  status: PlacementStatus
  moaReference: string | null
  moaValidFrom: string | null
  moaValidUntil: string | null
  moaStatus: MoaStatus
  requiredHours: number
  completedHours: number
  progressPercent: number
}

export function getCompanySupervisors(): Promise<CompanySupervisor[]> {
  return apiFetch('/company/supervisors')
}

export function createCompanySupervisor(
  input: CompanySupervisorInput,
): Promise<CompanySupervisor> {
  return apiFetch('/company/supervisors', { method: 'POST', body: input })
}

export function updateCompanySupervisor(
  id: number,
  input: CompanySupervisorInput,
): Promise<CompanySupervisor> {
  return apiFetch(`/company/supervisors/${id}`, { method: 'PUT', body: input })
}

export function deleteCompanySupervisor(id: number): Promise<void> {
  return apiFetch(`/company/supervisors/${id}`, { method: 'DELETE' })
}

export function getCompanyPlacements(): Promise<Placement[]> {
  return apiFetch('/company/placements')
}

export function updateCompanyPlacement(
  id: number,
  input: { supervisorId: number | null; endDate: string | null; status: PlacementStatus },
): Promise<Placement> {
  return apiFetch(`/company/placements/${id}`, { method: 'PATCH', body: input })
}
