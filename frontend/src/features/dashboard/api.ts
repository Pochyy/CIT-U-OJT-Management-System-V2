import type { StudentAttendanceSummary } from '@/features/attendance/types'
import type { AuditEntry } from '@/features/coordinator/api'
import { apiFetch } from '@/shared/lib/http'

export interface StudentDashboard {
  studentName: string
  studentNumber: string
  program: string | null
  yearLevel: number | null
  verificationStatus: string
  progress: StudentAttendanceSummary | null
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
  certificatesIssued: number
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
