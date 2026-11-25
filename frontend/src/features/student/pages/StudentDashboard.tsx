import { useAuth } from '@/features/auth/auth-context'
import { PhaseOnePanel } from '@/features/dashboard/PhaseOnePanel'
import { PortalShell } from '@/features/dashboard/PortalShell'

export function StudentDashboard() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <PortalShell
      title="Student dashboard"
      description="Your OJT workspace. Upload requirements, track coordinator verification, and prepare for internship applications."
    >
      <PhaseOnePanel
        user={user}
        nextSteps={[
          'Upload all OJT requirements and monitor their verification status.',
          'Browse open internships and submit applications (Phase 3).',
          'Log daily attendance and track completed OJT hours (Phase 4).',
        ]}
      />
    </PortalShell>
  )
}
