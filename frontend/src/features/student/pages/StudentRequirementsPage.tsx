import { MyDocumentsPage } from '@/features/documents/pages/MyDocumentsPage'

export function StudentRequirementsPage() {
  return (
    <MyDocumentsPage
      portal="student"
      title="OJT requirements"
      description="Upload the documents required for your internship. A coordinator reviews each file and can request a replacement."
    />
  )
}
