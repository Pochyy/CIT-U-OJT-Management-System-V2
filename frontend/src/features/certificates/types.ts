export interface Certificate {
  id: number
  applicationId: number
  studentName: string
  studentNumber: string
  companyName: string
  positionTitle: string
  completedHours: number
  requiredHours: number
  serial: string
  verificationCode: string
  issuedAt: string
  downloadUrl: string
  revoked: boolean
  revocationReason: string | null
  replacesCertificateId: number | null
}

export interface EligibleIntern {
  applicationId: number
  studentName: string
  studentNumber: string
  completedHours: number
  requiredHours: number
  progressPercent: number
  eligible: boolean
  issued: boolean
  completionSignedOff: boolean
  certificateId: number | null
}
