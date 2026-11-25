import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { KeyRound, Laptop, MailCheck } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'

import {
  changePassword,
  getSessions,
  revokeAllSessions,
  revokeOtherSessions,
  revokeSession,
} from '@/features/account/api'
import { useAuth } from '@/features/auth/auth-context'
import { resendVerification } from '@/features/auth/api'
import { strongPassword } from '@/features/auth/schemas'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDateTime } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Input } from '@/shared/ui/Input'
import { Spinner } from '@/shared/ui/Spinner'

export function SecurityPage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [passwordError, setPasswordError] = useState<string | null>(null)
  const [resendState, setResendState] = useState<'idle' | 'sending' | 'sent' | 'error'>('idle')

  const sessionsQuery = useQuery({ queryKey: ['auth', 'sessions'], queryFn: getSessions })

  const changeMutation = useMutation({
    mutationFn: () => changePassword(currentPassword, newPassword),
    onSuccess: async () => {
      await logout()
      navigate('/login?passwordChanged=1', { replace: true })
    },
    onError: (error: Error) => setPasswordError(error.message),
  })

  const revokeMutation = useMutation({
    mutationFn: (familyId: string) => revokeSession(familyId),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['auth', 'sessions'] }),
  })

  const revokeOthersMutation = useMutation({
    mutationFn: revokeOtherSessions,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['auth', 'sessions'] }),
  })

  const revokeAllMutation = useMutation({
    mutationFn: revokeAllSessions,
    onSuccess: async () => {
      await logout()
      navigate('/login', { replace: true })
    },
  })

  const onChangePassword = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setPasswordError(null)

    const policy = strongPassword.safeParse(newPassword)
    if (!policy.success) {
      setPasswordError(policy.error.issues[0]?.message ?? 'Choose a stronger password.')
      return
    }
    if (newPassword !== confirmPassword) {
      setPasswordError('Passwords do not match.')
      return
    }

    changeMutation.mutate()
  }

  const onResend = async () => {
    if (!user?.email) return
    setResendState('sending')
    try {
      await resendVerification(user.email)
      setResendState('sent')
    } catch {
      setResendState('error')
    }
  }

  if (!user) return null

  return (
    <PortalShell
      title="Security"
      description="Change your password, review active sessions, and confirm your email address."
    >
      <div className="space-y-5">
        <Card>
          <div className="flex items-start gap-3">
            <span className="flex size-10 items-center justify-center rounded-lg bg-brand-50 text-brand-800">
              <MailCheck className="size-5" aria-hidden="true" />
            </span>
            <div className="min-w-0 flex-1">
              <h2 className="text-lg font-bold text-slate-900">Email</h2>
              <p className="mt-1 text-sm text-slate-500">
                {user.email ?? 'No email on file. Add one from your profile to enable password recovery.'}
              </p>
              <div className="mt-3 flex flex-wrap items-center gap-3">
                <Badge tone={user.emailVerified ? 'success' : 'warning'}>
                  {user.emailVerified ? 'Verified' : 'Not verified'}
                </Badge>
                {!user.emailVerified && user.email ? (
                  <Button
                    variant="secondary"
                    onClick={onResend}
                    disabled={resendState === 'sending'}
                  >
                    {resendState === 'sending' ? 'Sending…' : 'Resend verification email'}
                  </Button>
                ) : null}
              </div>
              {resendState === 'sent' ? (
                <Alert tone="info" className="mt-3">
                  If the account is unverified, a new link has been sent.
                </Alert>
              ) : null}
              {resendState === 'error' ? (
                <Alert tone="error" className="mt-3">
                  Unable to send the verification email. Try again later.
                </Alert>
              ) : null}
            </div>
          </div>
        </Card>

        <Card>
          <div className="flex items-start gap-3">
            <span className="flex size-10 items-center justify-center rounded-lg bg-brand-50 text-brand-800">
              <KeyRound className="size-5" aria-hidden="true" />
            </span>
            <div className="min-w-0 flex-1">
              <h2 className="text-lg font-bold text-slate-900">Change password</h2>
              <p className="mt-1 text-sm text-slate-500">
                Changing your password signs out every other device.
              </p>

              <form className="mt-5 max-w-lg space-y-5" onSubmit={onChangePassword} noValidate>
                {passwordError ? <Alert tone="error">{passwordError}</Alert> : null}
                <Input
                  label="Current password"
                  type="password"
                  autoComplete="current-password"
                  value={currentPassword}
                  onChange={(event) => setCurrentPassword(event.target.value)}
                  required
                />
                <Input
                  label="New password"
                  type="password"
                  autoComplete="new-password"
                  hint="At least 10 characters with upper/lowercase, a number, and a symbol."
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
                <Button type="submit" disabled={changeMutation.isPending}>
                  {changeMutation.isPending ? 'Updating…' : 'Update password'}
                </Button>
              </form>
            </div>
          </div>
        </Card>

        <Card>
          <div className="flex items-start gap-3">
            <span className="flex size-10 items-center justify-center rounded-lg bg-brand-50 text-brand-800">
              <Laptop className="size-5" aria-hidden="true" />
            </span>
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold text-slate-900">Active sessions</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Sessions are created when you sign in on a device.
                  </p>
                </div>
                <div className="flex flex-wrap gap-2">
                  <Button
                    variant="secondary"
                    onClick={() => revokeOthersMutation.mutate()}
                    disabled={revokeOthersMutation.isPending}
                  >
                    Sign out other devices
                  </Button>
                  <Button
                    variant="secondary"
                    onClick={() => revokeAllMutation.mutate()}
                    disabled={revokeAllMutation.isPending}
                  >
                    Sign out all devices
                  </Button>
                </div>
              </div>

              <div className="mt-4 space-y-3">
                {sessionsQuery.isLoading ? (
                  <div className="flex items-center gap-3 text-sm text-slate-600">
                    <Spinner />
                    Loading sessions…
                  </div>
                ) : null}
                {sessionsQuery.isError ? (
                  <Alert tone="error">Unable to load sessions. Refresh the page and try again.</Alert>
                ) : null}
                {sessionsQuery.data?.length === 0 ? (
                  <p className="text-sm text-slate-500">No active sessions found.</p>
                ) : null}
                {sessionsQuery.data?.map((session) => (
                  <div
                    key={session.familyId}
                    className="flex flex-wrap items-start justify-between gap-3 rounded-lg border border-slate-200 p-4"
                  >
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="text-sm font-semibold text-slate-800">
                          {session.userAgent ?? 'Unknown device'}
                        </p>
                        {session.current ? <Badge tone="success">This device</Badge> : null}
                      </div>
                      <p className="mt-1 text-xs text-slate-500">
                        IP {session.ipAddress ?? 'unknown'} · Last used {formatDateTime(session.lastUsedAt)}
                      </p>
                      <p className="mt-0.5 text-xs text-slate-500">
                        Started {formatDateTime(session.startedAt)} · Expires {formatDateTime(session.expiresAt)}
                      </p>
                    </div>
                    {!session.current ? (
                      <Button
                        variant="secondary"
                        onClick={() => revokeMutation.mutate(session.familyId)}
                        disabled={revokeMutation.isPending}
                      >
                        Revoke
                      </Button>
                    ) : null}
                  </div>
                ))}
              </div>
            </div>
          </div>
        </Card>
      </div>
    </PortalShell>
  )
}
