import { FileQuestion } from 'lucide-react'
import { Link } from 'react-router-dom'

import { EmptyState } from '@/shared/ui/EmptyState'

export function NotFoundPage() {
  return (
    <div className="mx-auto flex min-h-screen max-w-lg flex-col justify-center px-4">
      <EmptyState
        icon={FileQuestion}
        title="Page not found"
        description="The page you requested does not exist or is not available in this phase."
      />
      <Link
        to="/"
        className="mt-6 text-center text-sm font-semibold text-brand-800 hover:text-brand-600"
      >
        Return to your dashboard
      </Link>
    </div>
  )
}
