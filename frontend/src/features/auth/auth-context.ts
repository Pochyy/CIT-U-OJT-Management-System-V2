import { createContext, useContext } from 'react'

import type { AuthUser } from '@/shared/types/api'

export type AuthStatus = 'loading' | 'authenticated' | 'anonymous'

export interface LoginCredentials {
  login: string
  password: string
}

export interface AuthContextValue {
  user: AuthUser | null
  status: AuthStatus
  login: (credentials: LoginCredentials) => Promise<AuthUser>
  logout: () => Promise<void>
  refresh: () => Promise<string | null>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return context
}
