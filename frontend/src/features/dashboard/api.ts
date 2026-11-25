import type { StudentAttendanceSummary } from '@/features/attendance/types'
import type { AuditEntry } from '@/features/coordinator/api'
import type { Enrollment } from '@/features/terms/api'
import type { Placement } from '@/features/placements/api'
import { apiFetch } from '@/shared/lib/http'

export interface StudentDashboard {
  studentName: string
  studentNumber: string
  program: string | null
  yearLevel: number | null
  verificationStatus: string
  progress: StudentAttendanceSummary | null
  enrollment: Enrollment | null
  placement: Placement | null
  applicationsTotal: number
  applicationsSubmitted: number
  applicationsShortlisted: number
  applicationsAccepted: number
  applicationsRejected: number
  applicationsWithdrawn: number
  documentsRequired: number
  documentsUploaded: number
  documentsVerified: number
  documentsPending: number
  certificatesIssued: number
  unreadNotifications: number
  openPostings: number
}

export interface CompanyDashboard {
  companyName: string
  verificationStatus: string
  moaReference: string | null
  moaValidFrom: string | null
  moaValidUntil: string | null
  moaStatus: string
  supervisors: number
  activePlacements: number
  completedPlacements: number
  postingsTotal: number
  postingsOpen: number
  postingsDraft: number
  postingsClosed: number
  totalSlots: number
  acceptedSlots: number
  applicationsTotal: number
  applicationsSubmitted: number
  applicationsShortlisted: number
  applicationsAccepted: number
  applicationsRejected: number
  applicationsWithdrawn: number
  documentsRequired: number
  documentsUploaded: number
  documentsVerified: number
  documentsPending: number
  certificatesIssued: number
  unreadNotifications: number
}

export interface AtRiskStudent {
  studentId: number
  userId: number
  studentName: string
  studentNumber: string
  companyName: string
  positionTitle: string
  completedHours: number
  requiredHours: number
  progressPercent: number
}

export interface CoordinatorDashboard {
  students: number
  companies: number
  pendingCompanies: number
  pendingDocuments: number
  openPostings: number
  acceptedPlacements: number
  activePlacements: number
  activeEnrollments: number
  supervisors: number
  certificatesIssued: number
  activeTermName: string | null
  atRisk: AtRiskStudent[]
  recentActivity: AuditEntry[]
}

export function getStudentDashboard(): Promise<StudentDashboard> {
  return apiFetch('/dashboard/student')
}

export function getCompanyDashboard(): Promise<CompanyDashboard> {
  return apiFetch('/dashboard/company')
}

export function getCoordinatorDashboard(): Promise<CoordinatorDashboard> {
  return apiFetch('/dashboard/coordinator')
}
