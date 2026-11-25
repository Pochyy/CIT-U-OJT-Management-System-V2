import { useAuth } from '@/features/auth/auth-context'
import { PhaseOnePanel } from '@/features/dashboard/PhaseOnePanel'
import { PortalShell } from '@/features/dashboard/PortalShell'

export function CompanyDashboard() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <PortalShell
      title="Company dashboard"
      description="Your hiring workspace. Phase 1 delivers the secure session, routing, and layout foundation; posting and applicant tools land in the next phases."
    >
      <PhaseOnePanel
        user={user}
        nextSteps={[
          'Complete the company profile and submit verification documents.',
          'Publish internship postings with slot and hour requirements.',
          'Review applicants, shortlist, and issue certificates.',
        ]}
      />
    </PortalShell>
  )
}
