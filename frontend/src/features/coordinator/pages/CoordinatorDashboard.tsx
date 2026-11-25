import { useAuth } from '@/features/auth/auth-context'
import { CoordinatorInviteCard } from '@/features/coordinator/components/CoordinatorInviteCard'
import { PhaseOnePanel } from '@/features/dashboard/PhaseOnePanel'
import { PortalShell } from '@/features/dashboard/PortalShell'

export function CoordinatorDashboard() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <PortalShell
      title="Coordinator dashboard"
      description="Your oversight workspace. Review verification submissions, monitor progress, and invite additional coordinators."
    >
      <PhaseOnePanel
        user={user}
        nextSteps={[
          'Review student and company verification submissions.',
          'Monitor attendance and OJT hour progress per student.',
          'Publish announcements and manage partner companies.',
        ]}
      />
      <CoordinatorInviteCard />
    </PortalShell>
  )
}
