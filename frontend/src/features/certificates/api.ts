import type { Certificate, EligibleIntern } from '@/features/certificates/types'
import { apiDownload, apiFetch, saveBlob } from '@/shared/lib/http'

export interface CertificateVerification {
  serial: string
  studentName: string
  studentNumber: string
  companyName: string
  positionTitle: string
  completedHours: number
  issuedAt: string
  valid: boolean
  revoked: boolean
  revocationReason: string | null
}

export function getCompanyCertificates(): Promise<Certificate[]> {
  return apiFetch<Certificate[]>('/company/certificates')
}

export function getEligibleInterns(): Promise<EligibleIntern[]> {
  return apiFetch<EligibleIntern[]>('/company/certificates/eligible')
}

export function issueCertificate(applicationId: number): Promise<Certificate> {
  return apiFetch<Certificate>('/company/certificates', {
    method: 'POST',
    body: { applicationId },
  })
}

export function getStudentCertificates(): Promise<Certificate[]> {
  return apiFetch<Certificate[]>('/student/certificates')
}

export async function downloadCertificate(downloadUrl: string): Promise<void> {
  const { blob, filename } = await apiDownload(downloadUrl)
  saveBlob(blob, filename)
}

export function verifyCertificate(code: string): Promise<CertificateVerification> {
  return apiFetch<CertificateVerification>(
    `/certificates/verify/${encodeURIComponent(code.trim())}`,
    { auth: false },
  )
}

export function getCoordinatorCertificates(): Promise<Certificate[]> {
  return apiFetch('/coordinator/certificates')
}

export function getCoordinatorEligibleInterns(): Promise<EligibleIntern[]> {
  return apiFetch('/coordinator/certificates/eligible')
}

export function issueCoordinatorCertificate(applicationId: number): Promise<Certificate> {
  return apiFetch('/coordinator/certificates/issue', {
    method: 'POST',
    body: { applicationId },
  })
}

export function bulkIssueCoordinatorCertificates(): Promise<Certificate[]> {
  return apiFetch('/coordinator/certificates/bulk-issue', { method: 'POST' })
}

export function revokeCertificate(id: number, reason: string): Promise<Certificate> {
  return apiFetch(`/coordinator/certificates/${id}/revoke`, {
    method: 'POST',
    body: { reason },
  })
}

export function reissueCertificate(id: number, reason: string): Promise<Certificate> {
  return apiFetch(`/coordinator/certificates/${id}/reissue`, {
    method: 'POST',
    body: { reason },
  })
}
