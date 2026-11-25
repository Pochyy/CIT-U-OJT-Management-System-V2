import type { DocumentView } from '@/features/documents/types'
import type { Internship, PageResponse } from '@/features/internships/types'
import type { StudentAttendanceSummary } from '@/features/attendance/types'
import type { Enrollment } from '@/features/terms/api'
import type { Placement } from '@/features/placements/api'
import type { CompanySupervisor } from '@/features/placements/api'
import { apiFetch } from '@/shared/lib/http'

export type AccountStatus = 'ACTIVE' | 'SUSPENDED' | 'INACTIVE'
export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'REJECTED'

export interface CoordinatorStudentRow {
  id: number
  userId: number
  studentNumber: string
  firstName: string | null
  lastName: string | null
  email: string | null
  program: string | null
  yearLevel: number | null
  department: string | null
  phone: string | null
  userStatus: string
  verificationStatus: string
  createdAt: string
}

export interface CoordinatorCompanyRow {
  id: number
  userId: number
  companyName: string
  email: string | null
  industry: string | null
  companySize: string | null
  website: string | null
  phone: string | null
  address: string | null
  about: string | null
  userStatus: string
  verificationStatus: string
  verifiedAt: string | null
  moaReference: string | null
  moaValidFrom: string | null
  moaValidUntil: string | null
  createdAt: string
}

export interface CoordinatorApplicationSummary {
  id: number
  positionTitle: string
  companyName: string
  studentName: string
  studentNumber: string
  status: string
  notes: string | null
  appliedAt: string
  decidedAt: string | null
}

export interface CoordinatorCertificateSummary {
  id: number
  serial: string
  verificationCode: string
  studentName: string
  studentNumber: string
  companyName: string
  positionTitle: string
  issuedAt: string
  revoked: boolean
  revocationReason: string | null
}

export interface CoordinatorStudentDetail {
  student: CoordinatorStudentRow
  progress: StudentAttendanceSummary | null
  enrollment: Enrollment | null
  placement: Placement | null
  applications: CoordinatorApplicationSummary[]
  documents: DocumentView[]
  certificates: CoordinatorCertificateSummary[]
}

export interface CoordinatorCompanyDetail {
  company: CoordinatorCompanyRow
  postings: Internship[]
  applications: CoordinatorApplicationSummary[]
  documents: DocumentView[]
  certificates: CoordinatorCertificateSummary[]
  supervisors: CompanySupervisor[]
}

export interface AuditEntry {
  id: number
  actorId: number | null
  actorName: string | null
  actorEmail: string | null
  action: string
  entityType: string
  entityId: number | null
  beforeJson: string | null
  afterJson: string | null
  createdAt: string
}

function query(params: Record<string, string | number | undefined>): string {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== '') {
      search.set(key, String(value))
    }
  }
  const text = search.toString()
  return text ? `?${text}` : ''
}

export function getCoordinatorStudents(params: {
  q?: string
  status?: string
  verification?: string
  page: number
  size?: number
}): Promise<PageResponse<CoordinatorStudentRow>> {
  return apiFetch(`/coordinator/students${query({ ...params, size: params.size ?? 20 })}`)
}

export function getCoordinatorStudent(id: number): Promise<CoordinatorStudentDetail> {
  return apiFetch(`/coordinator/students/${id}`)
}

export function updateCoordinatorStudentStatus(
  id: number,
  status: string,
  reason?: string,
): Promise<CoordinatorStudentRow> {
  return apiFetch(`/coordinator/students/${id}/status`, {
    method: 'PATCH',
    body: { status, reason },
  })
}

export function getCoordinatorCompanies(params: {
  q?: string
  status?: string
  verification?: string
  page: number
  size?: number
}): Promise<PageResponse<CoordinatorCompanyRow>> {
  return apiFetch(`/coordinator/companies${query({ ...params, size: params.size ?? 20 })}`)
}

export function getCoordinatorCompany(id: number): Promise<CoordinatorCompanyDetail> {
  return apiFetch(`/coordinator/companies/${id}`)
}

export function updateCoordinatorCompanyStatus(
  id: number,
  status: string,
  reason?: string,
): Promise<CoordinatorCompanyRow> {
  return apiFetch(`/coordinator/companies/${id}/status`, {
    method: 'PATCH',
    body: { status, reason },
  })
}

export function updateCoordinatorCompanyVerification(
  id: number,
  status: string,
  reason?: string,
): Promise<CoordinatorCompanyRow> {
  return apiFetch(`/coordinator/companies/${id}/verification`, {
    method: 'PATCH',
    body: { status, reason },
  })
}

export function updateCoordinatorCompanyMoa(
  id: number,
  input: { reference?: string; validFrom?: string; validUntil?: string },
): Promise<CoordinatorCompanyRow> {
  return apiFetch(`/coordinator/companies/${id}/moa`, {
    method: 'PATCH',
    body: input,
  })
}

export function getAuditLog(params: {
  action?: string
  entityType?: string
  actorId?: number
  from?: string
  to?: string
  page: number
  size?: number
}): Promise<PageResponse<AuditEntry>> {
  return apiFetch(`/coordinator/audit${query({ ...params, size: params.size ?? 25 })}`)
}
