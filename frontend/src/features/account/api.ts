import { apiFetch } from '@/shared/lib/http'

export interface StudentProfileDetails {
  id: number
  studentNumber: string
  program: string | null
  yearLevel: number | null
  department: string | null
  phone: string | null
  verificationStatus: string
  verifiedAt: string | null
}

export interface CompanyProfileDetails {
  id: number
  companyName: string
  industry: string | null
  companySize: string | null
  website: string | null
  phone: string | null
  address: string | null
  about: string | null
  verificationStatus: string
  verifiedAt: string | null
  moaReference: string | null
  moaValidFrom: string | null
  moaValidUntil: string | null
}

export interface CoordinatorProfileDetails {
  id: number
  employeeNumber: string | null
  department: string | null
  program: string | null
  officeHours: string | null
  campus: string | null
}

export interface Profile {
  id: number
  email: string | null
  emailVerified: boolean
  firstName: string | null
  lastName: string | null
  role: string
  status: string
  student: StudentProfileDetails | null
  company: CompanyProfileDetails | null
  coordinator: CoordinatorProfileDetails | null
}

export interface ProfileUpdateInput {
  firstName: string
  lastName: string
  email?: string
  program?: string
  yearLevel?: number
  department?: string
  phone?: string
  companyName?: string
  industry?: string
  companySize?: string
  website?: string
  address?: string
  about?: string
}

export interface Session {
  familyId: string
  current: boolean
  userAgent: string | null
  ipAddress: string | null
  startedAt: string
  lastUsedAt: string
  expiresAt: string
}

export function getProfile(): Promise<Profile> {
  return apiFetch<Profile>('/profile')
}

export function updateProfile(input: ProfileUpdateInput): Promise<Profile> {
  return apiFetch<Profile>('/profile', { method: 'PUT', body: input })
}

export function changePassword(currentPassword: string, newPassword: string): Promise<void> {
  return apiFetch<void>('/auth/change-password', {
    method: 'POST',
    body: { currentPassword, newPassword },
  })
}

export function getSessions(): Promise<Session[]> {
  return apiFetch<Session[]>('/auth/sessions')
}

export function revokeSession(familyId: string): Promise<void> {
  return apiFetch<void>(`/auth/sessions/${encodeURIComponent(familyId)}`, { method: 'DELETE' })
}

export function revokeOtherSessions(): Promise<void> {
  return apiFetch<void>('/auth/sessions/revoke-others', { method: 'POST' })
}

export function revokeAllSessions(): Promise<void> {
  return apiFetch<void>('/auth/sessions/revoke-all', { method: 'POST' })
}
