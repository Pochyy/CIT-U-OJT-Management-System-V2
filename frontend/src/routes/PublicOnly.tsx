import type { ReactNode } from 'react'
import { Navigate } from 'react-router-dom'

import { useAuth } from '@/features/auth/auth-context'
import { homeForRole } from '@/routes/paths'
import { FullPageLoader } from '@/shared/ui/Spinner'

export function PublicOnly({ children }: { children: ReactNode }) {
  const { status, user } = useAuth()

  if (status === 'loading') {
    return <FullPageLoader label="Checking your session…" />
  }

  if (status === 'authenticated' && user) {
    return <Navigate to={homeForRole(user.role)} replace />
  }

  return <>{children}</>
}
