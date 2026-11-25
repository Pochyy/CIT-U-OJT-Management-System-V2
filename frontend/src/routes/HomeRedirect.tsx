import { Navigate } from 'react-router-dom'

import { useAuth } from '@/features/auth/auth-context'
import { homeForRole } from '@/routes/paths'
import { FullPageLoader } from '@/shared/ui/Spinner'

export function HomeRedirect() {
  const { status, user } = useAuth()

  if (status === 'loading') {
    return <FullPageLoader />
  }

  if (status === 'anonymous' || !user) {
    return <Navigate to="/login" replace />
  }

  return <Navigate to={homeForRole(user.role)} replace />
}
