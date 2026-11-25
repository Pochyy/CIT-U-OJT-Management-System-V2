import { MyDocumentsPage } from '@/features/documents/pages/MyDocumentsPage'

export function CompanyVerificationPage() {
  return (
    <MyDocumentsPage
      portal="company"
      title="Company verification"
      description="Submit your business permit, MOA, accreditation, and training plan. Files stay private and are only visible to you and the OJT coordinator."
    />
  )
}
