import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'

import { resendVerification, verifyEmail } from '@/features/auth/api'
import { AuthShell } from '@/features/auth/components/AuthShell'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Input } from '@/shared/ui/Input'
import { Spinner } from '@/shared/ui/Spinner'

type State = 'verifying' | 'success' | 'error' | 'idle'

export function VerifyEmailPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') ?? ''
  const [state, setState] = useState<State>(token ? 'verifying' : 'idle')
  const [message, setMessage] = useState<string | null>(null)
  const [email, setEmail] = useState('')
  const [resendStatus, setResendStatus] = useState<'idle' | 'sending' | 'sent' | 'error'>('idle')
  const started = useRef(false)

  useEffect(() => {
    if (!token || started.current) return
    started.current = true

    void verifyEmail(token)
      .then(() => setState('success'))
      .catch((error: Error) => {
        setMessage(error.message)
        setState('error')
      })
  }, [token])

  const onResend = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setResendStatus('sending')
    try {
      await resendVerification(email.trim())
      setResendStatus('sent')
    } catch {
      setResendStatus('error')
    }
  }

  return (
    <AuthShell
      title="Verify your email"
      subtitle="Confirming your email keeps password recovery and account notices working."
      footer={
        <>
          Already verified?{' '}
          <Link to="/login" className="font-semibold text-brand-800 hover:text-brand-600">
            Sign in
          </Link>
        </>
      }
    >
      {state === 'verifying' ? (
        <div className="flex items-center justify-center gap-3 py-8 text-sm text-slate-600">
          <Spinner />
          Verifying your link…
        </div>
      ) : null}

      {state === 'success' ? (
        <div className="space-y-4">
          <Alert tone="success" title="Email verified">
            Your email address is now verified. You can sign in and continue using the portal.
          </Alert>
          <Link
            to="/login"
            className="block rounded-lg bg-brand-800 px-4 py-2.5 text-center text-sm font-semibold text-white hover:bg-brand-700"
          >
            Continue to sign in
          </Link>
        </div>
      ) : null}

      {state === 'error' ? <Alert tone="error">{message ?? 'This link is invalid or expired.'}</Alert> : null}

      {state !== 'verifying' && state !== 'success' ? (
        <div className="mt-5 space-y-4 border-t border-slate-200 pt-5">
          <div>
            <p className="text-sm font-semibold text-slate-800">Need a new verification link?</p>
            <p className="mt-1 text-xs text-slate-500">
              Enter the email on your account and we will send another link.
            </p>
          </div>
          {resendStatus === 'sent' ? (
            <Alert tone="info">
              If that email belongs to an unverified account, a new link has been sent.
            </Alert>
          ) : resendStatus === 'error' ? (
            <Alert tone="error">Unable to send the link. Try again later.</Alert>
          ) : (
            <form className="space-y-4" onSubmit={onResend} noValidate>
              <Input
                label="Account email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                required
              />
              <Button type="submit" fullWidth disabled={resendStatus === 'sending' || !email.trim()}>
                {resendStatus === 'sending' ? 'Sending…' : 'Resend verification email'}
              </Button>
            </form>
          )}
        </div>
      ) : null}
    </AuthShell>
  )
}
