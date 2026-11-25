import type { ReactNode } from 'react'
import { Navigate } from 'react-router-dom'

import { useAuth } from '@/features/auth/auth-context'
import { homeForRole } from '@/routes/paths'
import type { Role } from '@/shared/types/api'

export function RoleRoute({ allow, children }: { allow: Role; children: ReactNode }) {
  const { user } = useAuth()

  if (!user) {
    return <Navigate to="/login" replace />
  }

  if (user.role !== allow) {
    return <Navigate to={homeForRole(user.role)} replace />
  }

  return <>{children}</>
}
