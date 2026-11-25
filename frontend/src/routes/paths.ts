import type { Role } from '@/shared/types/api'

export const ROLE_HOME: Record<Role, string> = {
  STUDENT: '/student',
  COMPANY: '/company',
  COORDINATOR: '/coordinator',
  ADMIN: '/coordinator',
}

export function homeForRole(role: Role): string {
  return ROLE_HOME[role] ?? '/login'
}
