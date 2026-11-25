import { useAuth } from '@/features/auth/auth-context'
import { PhaseOnePanel } from '@/features/dashboard/PhaseOnePanel'
import { PortalShell } from '@/features/dashboard/PortalShell'

export function CoordinatorDashboard() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <PortalShell
      title="Coordinator dashboard"
      description="Your oversight workspace. Phase 1 delivers the secure session, routing, and layout foundation; verification and monitoring tools land in the next phases."
    >
      <PhaseOnePanel
        user={user}
        nextSteps={[
          'Review student and company verification submissions.',
          'Monitor attendance and OJT hour progress per student.',
          'Publish announcements and manage partner companies.',
        ]}
      />
    </PortalShell>
  )
}
