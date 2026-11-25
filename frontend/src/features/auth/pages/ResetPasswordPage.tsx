import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'

import { resetPassword } from '@/features/auth/api'
import { AuthShell } from '@/features/auth/components/AuthShell'
import { strongPassword } from '@/features/auth/schemas'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Input } from '@/shared/ui/Input'

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') ?? ''
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [done, setDone] = useState(false)

  const onSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)

    const policy = strongPassword.safeParse(newPassword)
    if (!policy.success) {
      setError(policy.error.issues[0]?.message ?? 'Choose a stronger password.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.')
      return
    }

    setSubmitting(true)
    try {
      await resetPassword(token, newPassword)
      setDone(true)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Unable to reset your password.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthShell
      title="Choose a new password"
      subtitle="Use at least 10 characters with upper and lowercase letters, a number, and a symbol."
      footer={
        <>
          Need a new link?{' '}
          <Link to="/forgot-password" className="font-semibold text-brand-800 hover:text-brand-600">
            Request another
          </Link>
        </>
      }
    >
      {!token ? (
        <div className="space-y-4">
          <Alert tone="error">This reset link is missing its token.</Alert>
          <Link
            to="/forgot-password"
            className="block rounded-lg bg-brand-800 px-4 py-2.5 text-center text-sm font-semibold text-white hover:bg-brand-700"
          >
            Request a new link
          </Link>
        </div>
      ) : done ? (
        <div className="space-y-4">
          <Alert tone="success" title="Password updated">
            Your password has been changed and all other sessions were signed out.
          </Alert>
          <Link
            to="/login"
            className="block rounded-lg bg-brand-800 px-4 py-2.5 text-center text-sm font-semibold text-white hover:bg-brand-700"
          >
            Sign in with your new password
          </Link>
        </div>
      ) : (
        <form className="space-y-5" onSubmit={onSubmit} noValidate>
          {error ? <Alert tone="error">{error}</Alert> : null}
          <Input
            label="New password"
            type="password"
            autoComplete="new-password"
            value={newPassword}
            onChange={(event) => setNewPassword(event.target.value)}
            required
          />
          <Input
            label="Confirm new password"
            type="password"
            autoComplete="new-password"
            value={confirmPassword}
            onChange={(event) => setConfirmPassword(event.target.value)}
            required
          />
          <Button type="submit" fullWidth disabled={submitting}>
            {submitting ? 'Updating…' : 'Update password'}
          </Button>
        </form>
      )}
    </AuthShell>
  )
}
