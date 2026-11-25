import type { Certificate, EligibleIntern } from '@/features/certificates/types'
import { apiDownload, apiFetch, saveBlob } from '@/shared/lib/http'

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
