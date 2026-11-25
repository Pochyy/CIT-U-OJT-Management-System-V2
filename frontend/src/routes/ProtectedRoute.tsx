import { Navigate, Outlet } from 'react-router-dom'

import { useAuth } from '@/features/auth/auth-context'
import { FullPageLoader } from '@/shared/ui/Spinner'

export function ProtectedRoute() {
  const { status } = useAuth()

  if (status === 'loading') {
    return <FullPageLoader label="Restoring your session…" />
  }

  if (status === 'anonymous') {
    return <Navigate to="/login" replace />
  }

  return <Outlet />
}
