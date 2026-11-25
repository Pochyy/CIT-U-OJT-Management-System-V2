export type Role = 'STUDENT' | 'COMPANY' | 'COORDINATOR' | 'ADMIN'

export interface AuthUser {
  id: number
  email: string | null
  emailVerified: boolean
  firstName: string | null
  lastName: string | null
  role: Role
  status: string
  studentNumber: string | null
  companyId: number | null
}

export interface AuthResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  user: AuthUser
}

export interface ApiProblem {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  code?: string
  errors?: Record<string, string>
}
