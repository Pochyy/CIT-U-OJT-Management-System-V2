import { apiFetch } from '@/shared/lib/http'
import type { AuthUser } from '@/shared/types/api'

export interface RegisterStudentInput {
  studentNumber: string
  email?: string
  firstName: string
  lastName: string
  password: string
  confirmPassword: string
  program?: string
  yearLevel?: number
  department?: string
  phone?: string
}

export interface RegisterCompanyInput {
  companyName: string
  email: string
  firstName: string
  lastName: string
  password: string
  confirmPassword: string
  phone?: string
  address?: string
}

export interface RegisterCoordinatorInput {
  inviteToken: string
  firstName: string
  lastName: string
  password: string
  confirmPassword: string
  department?: string
  program?: string
  employeeNumber?: string
}

export interface CoordinatorInviteDetails {
  email: string
  expiresAt: string
}

export function registerStudent(input: RegisterStudentInput): Promise<AuthUser> {
  return apiFetch<AuthUser>('/auth/register/student', {
    method: 'POST',
    body: input,
    auth: false,
  })
}

export function registerCompany(input: RegisterCompanyInput): Promise<AuthUser> {
  return apiFetch<AuthUser>('/auth/register/company', {
    method: 'POST',
    body: input,
    auth: false,
  })
}

export function registerCoordinator(input: RegisterCoordinatorInput): Promise<AuthUser> {
  return apiFetch<AuthUser>('/auth/register/coordinator', {
    method: 'POST',
    body: input,
    auth: false,
  })
}

export function validateCoordinatorInvite(token: string): Promise<CoordinatorInviteDetails> {
  return apiFetch<CoordinatorInviteDetails>(`/auth/invites/${encodeURIComponent(token)}`, {
    auth: false,
  })
}

export function forgotPassword(email: string): Promise<void> {
  return apiFetch<void>('/auth/forgot-password', {
    method: 'POST',
    body: { email },
    auth: false,
  })
}

export function resetPassword(token: string, newPassword: string): Promise<void> {
  return apiFetch<void>('/auth/reset-password', {
    method: 'POST',
    body: { token, newPassword },
    auth: false,
  })
}

export function verifyEmail(token: string): Promise<void> {
  return apiFetch<void>('/auth/verify-email', {
    method: 'POST',
    body: { token },
    auth: false,
  })
}

export function resendVerification(email: string): Promise<void> {
  return apiFetch<void>('/auth/verify-email/resend', {
    method: 'POST',
    body: { email },
    auth: false,
  })
}
