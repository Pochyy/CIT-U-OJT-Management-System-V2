export type ApplicationStatus = 'SUBMITTED' | 'SHORTLISTED' | 'ACCEPTED' | 'REJECTED' | 'WITHDRAWN'

export interface StudentApplication {
  id: number
  internshipId: number
  positionTitle: string
  companyName: string
  status: ApplicationStatus
  coverLetter: string | null
  notes: string | null
  appliedAt: string
  decidedAt: string | null
}

export interface CompanyApplication {
  id: number
  internshipId: number
  positionTitle: string
  studentId: number
  studentName: string
  studentNumber: string
  program: string | null
  email: string | null
  phone: string | null
  status: ApplicationStatus
  coverLetter: string | null
  notes: string | null
  appliedAt: string
  decidedAt: string | null
  decidedBy: string | null
}
