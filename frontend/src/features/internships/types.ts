export type InternshipStatus = 'DRAFT' | 'OPEN' | 'CLOSED'

export interface Internship {
  id: number
  companyId: number
  companyName: string
  positionTitle: string
  department: string
  description: string
  requiredSkills: string[]
  totalSlots: number
  acceptedCount: number
  requiredHours: number | null
  workSetup: string
  startDate: string
  deadline: string
  status: InternshipStatus
  applicationsCount: number
  createdAt: string
}

export interface InternshipInput {
  positionTitle: string
  department: string
  description: string
  requiredSkills: string[]
  totalSlots: number
  requiredHours: number | null
  workSetup: string
  startDate: string
  deadline: string
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}
