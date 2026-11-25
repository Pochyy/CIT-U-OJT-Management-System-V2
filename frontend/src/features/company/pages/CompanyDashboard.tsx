import { useAuth } from '@/features/auth/auth-context'
import { PhaseOnePanel } from '@/features/dashboard/PhaseOnePanel'
import { PortalShell } from '@/features/dashboard/PortalShell'

export function CompanyDashboard() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <PortalShell
      title="Company dashboard"
      description="Your hiring workspace. Submit verification documents, manage company details, and prepare internship postings."
    >
      <PhaseOnePanel
        user={user}
        nextSteps={[
          'Upload the business permit, MOA, accreditation, and training plan.',
          'Publish internship postings with slot and hour requirements (Phase 3).',
          'Review applicants and issue certificates (Phase 3–5).',
        ]}
      />
    </PortalShell>
  )
}
