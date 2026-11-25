import { Award, ShieldCheck, ShieldX } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'

import { AuthShell } from '@/features/auth/components/AuthShell'
import { verifyCertificate, type CertificateVerification } from '@/features/certificates/api'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Input } from '@/shared/ui/Input'
import { Spinner } from '@/shared/ui/Spinner'

export function VerifyCertificatePage() {
  const [searchParams] = useSearchParams()
  const [code, setCode] = useState(searchParams.get('code') ?? '')
  const [result, setResult] = useState<CertificateVerification | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [checking, setChecking] = useState(false)
  const autoChecked = useRef(false)

  const verify = async (value: string) => {
    setChecking(true)
    setError(null)
    setResult(null)
    try {
      setResult(await verifyCertificate(value))
    } catch (caught) {
      setError(
        caught instanceof Error
          ? caught.message
          : 'This code could not be verified. Check it and try again.',
      )
    } finally {
      setChecking(false)
    }
  }

  useEffect(() => {
    const initial = searchParams.get('code')
    if (initial && !autoChecked.current) {
      autoChecked.current = true
      void verify(initial)
    }
    // The initial query code is verified once on mount.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <AuthShell
      title="Verify a certificate"
      subtitle="Enter the verification code printed on a CIT-U OJT certificate."
      footer={
        <>
          Back to the portal?{' '}
          <Link to="/login" className="font-semibold text-brand-800 hover:text-brand-600">
            Sign in
          </Link>
        </>
      }
    >
      <form
        className="space-y-4"
        onSubmit={(event) => {
          event.preventDefault()
          void verify(code)
        }}
      >
        <Input
          label="Verification code"
          placeholder="43D24DBDA7"
          value={code}
          onChange={(event) => setCode(event.target.value)}
          required
        />
        <Button type="submit" fullWidth disabled={checking || !code.trim()}>
          {checking ? 'Checking…' : 'Verify certificate'}
        </Button>
      </form>

      {checking ? (
        <div className="mt-5 flex items-center gap-3 text-sm text-slate-500">
          <Spinner />
          Checking the registry…
        </div>
      ) : null}

      {error ? (
        <Alert tone="error" className="mt-5" title="Not verified">
          {error}
        </Alert>
      ) : null}

      {result ? (
        <div
          className={
            result.valid
              ? 'mt-5 rounded-xl border border-emerald-200 bg-emerald-50 p-5'
              : 'mt-5 rounded-xl border border-red-200 bg-red-50 p-5'
          }
        >
          <div
            className={
              result.valid
                ? 'flex items-center gap-2 text-emerald-800'
                : 'flex items-center gap-2 text-red-800'
            }
          >
            {result.valid ? (
              <ShieldCheck className="size-5" aria-hidden="true" />
            ) : (
              <ShieldX className="size-5" aria-hidden="true" />
            )}
            <p className="font-bold">{result.valid ? 'Valid certificate' : 'Certificate revoked'}</p>
          </div>
          <dl
            className={
              result.valid
                ? 'mt-4 space-y-2 text-sm text-emerald-900'
                : 'mt-4 space-y-2 text-sm text-red-900'
            }
          >
            <div className="flex justify-between gap-4">
              <dt className={result.valid ? 'text-emerald-700' : 'text-red-700'}>Student</dt>
              <dd className="font-semibold">{result.studentName}</dd>
            </div>
            <div className="flex justify-between gap-4">
              <dt className={result.valid ? 'text-emerald-700' : 'text-red-700'}>Student number</dt>
              <dd className="font-semibold">{result.studentNumber}</dd>
            </div>
            <div className="flex justify-between gap-4">
              <dt className={result.valid ? 'text-emerald-700' : 'text-red-700'}>Company</dt>
              <dd className="font-semibold">{result.companyName}</dd>
            </div>
            <div className="flex justify-between gap-4">
              <dt className={result.valid ? 'text-emerald-700' : 'text-red-700'}>Position</dt>
              <dd className="font-semibold">{result.positionTitle}</dd>
            </div>
            <div className="flex justify-between gap-4">
              <dt className={result.valid ? 'text-emerald-700' : 'text-red-700'}>Hours</dt>
              <dd className="font-semibold">{result.completedHours}</dd>
            </div>
            <div className="flex justify-between gap-4">
              <dt className={result.valid ? 'text-emerald-700' : 'text-red-700'}>Issued</dt>
              <dd className="font-semibold">{formatDate(result.issuedAt)}</dd>
            </div>
            <div className="flex justify-between gap-4">
              <dt className={result.valid ? 'text-emerald-700' : 'text-red-700'}>Serial</dt>
              <dd className="font-mono text-xs font-semibold">{result.serial}</dd>
            </div>
            {result.revoked && result.revocationReason ? (
              <div className="flex justify-between gap-4">
                <dt className="text-red-700">Revocation reason</dt>
                <dd className="text-right font-semibold">{result.revocationReason}</dd>
              </div>
            ) : null}
          </dl>
          <p
            className={
              result.valid
                ? 'mt-4 flex items-center gap-2 text-xs text-emerald-700'
                : 'mt-4 flex items-center gap-2 text-xs text-red-700'
            }
          >
            <Award className="size-3.5" aria-hidden="true" />
            {result.valid
              ? 'Verified against the CIT-U OJT certificate registry.'
              : 'This certificate is no longer valid. Contact the CIT-U OJT office for a replacement.'}
          </p>
        </div>
      ) : null}
    </AuthShell>
  )
}
