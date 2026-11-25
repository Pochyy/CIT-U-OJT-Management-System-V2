import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'

import {
  AuthContext,
  type AuthContextValue,
  type AuthStatus,
  type LoginCredentials,
} from '@/features/auth/auth-context'
import { apiFetch, setAccessToken, setRefreshHandler } from '@/shared/lib/http'
import type { AuthResponse, AuthUser } from '@/shared/types/api'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null)
  const [status, setStatus] = useState<AuthStatus>('loading')
  const bootstrapped = useRef(false)
  const refreshInFlight = useRef<Promise<string | null> | null>(null)

  const refresh = useCallback((): Promise<string | null> => {
    if (!refreshInFlight.current) {
      refreshInFlight.current = (async () => {
        try {
          const data = await apiFetch<AuthResponse>('/auth/refresh', {
            method: 'POST',
            auth: false,
          })
          setAccessToken(data.accessToken)
          setUser(data.user)
          setStatus('authenticated')
          return data.accessToken
        } catch {
          setAccessToken(null)
          setUser(null)
          setStatus('anonymous')
          return null
        } finally {
          refreshInFlight.current = null
        }
      })()
    }

    return refreshInFlight.current
  }, [])

  useEffect(() => {
    setRefreshHandler(refresh)

    if (!bootstrapped.current) {
      bootstrapped.current = true
      void refresh()
    }

    return () => setRefreshHandler(null)
  }, [refresh])

  const login = useCallback(async (credentials: LoginCredentials): Promise<AuthUser> => {
    const data = await apiFetch<AuthResponse>('/auth/login', {
      method: 'POST',
      body: credentials,
      auth: false,
    })

    setAccessToken(data.accessToken)
    setUser(data.user)
    setStatus('authenticated')
    return data.user
  }, [])

  const logout = useCallback(async (): Promise<void> => {
    try {
      await apiFetch<void>('/auth/logout', { method: 'POST' })
    } catch {
      // Clearing local state is the priority even if revocation fails.
    } finally {
      setAccessToken(null)
      setUser(null)
      setStatus('anonymous')
    }
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({ user, status, login, logout, refresh }),
    [user, status, login, logout, refresh],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
