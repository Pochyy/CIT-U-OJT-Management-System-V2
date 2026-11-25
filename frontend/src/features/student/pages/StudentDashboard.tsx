import { useAuth } from '@/features/auth/auth-context'
import { PhaseOnePanel } from '@/features/dashboard/PhaseOnePanel'
import { PortalShell } from '@/features/dashboard/PortalShell'

export function StudentDashboard() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <PortalShell
      title="Student dashboard"
      description="Your OJT workspace. Phase 1 delivers the secure session, routing, and layout foundation; internship features land in the next phases."
    >
      <PhaseOnePanel
        user={user}
        nextSteps={[
          'Complete your student profile and upload OJT requirements.',
          'Browse open internships and submit applications.',
          'Track application status and log daily attendance.',
        ]}
      />
    </PortalShell>
  )
}
