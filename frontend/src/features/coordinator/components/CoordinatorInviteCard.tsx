import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Check, Copy, MailPlus } from 'lucide-react'
import { useState } from 'react'

import { createCoordinatorInvite, getCoordinatorInvites } from '@/features/documents/api'
import type { CreatedInvite } from '@/features/documents/types'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Input } from '@/shared/ui/Input'

export function CoordinatorInviteCard() {
  const queryClient = useQueryClient()
  const [email, setEmail] = useState('')
  const [created, setCreated] = useState<CreatedInvite | null>(null)
  const [copied, setCopied] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const invitesQuery = useQuery({
    queryKey: ['coordinator', 'invites'],
    queryFn: getCoordinatorInvites,
  })

  const createMutation = useMutation({
    mutationFn: createCoordinatorInvite,
    onSuccess: async (invite) => {
      setCreated(invite)
      setEmail('')
      setCopied(false)
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['coordinator', 'invites'] })
    },
    onError: (mutationError: Error) => setError(mutationError.message),
  })

  const inviteLink = created
    ? `${window.location.origin}/register?invite=${encodeURIComponent(created.token)}`
    : ''

  const copyLink = async () => {
    if (!inviteLink) return
    try {
      await navigator.clipboard.writeText(inviteLink)
      setCopied(true)
      setError(null)
    } catch {
      setError('Copy failed. Select the link and copy it manually.')
    }
  }

  return (
    <Card className="mt-5">
      <div className="flex items-start gap-3">
        <span className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-brand-800">
          <MailPlus className="size-5" aria-hidden="true" />
        </span>
        <div>
          <h2 className="text-base font-bold text-slate-900">Invite a coordinator</h2>
          <p className="mt-1 text-sm text-slate-500">
            Coordinator accounts are invite-only. Invites expire after seven days and are single-use.
          </p>
        </div>
      </div>

      <form
        className="mt-5 flex flex-col gap-3 sm:flex-row sm:items-end"
        onSubmit={(event) => {
          event.preventDefault()
          if (!email.trim()) {
            setError('Enter the coordinator email.')
            return
          }
          setError(null)
          createMutation.mutate(email.trim())
        }}
      >
        <div className="flex-1">
          <Input
            label="Coordinator email"
            type="email"
            placeholder="name@citu.edu"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
          />
        </div>
        <Button type="submit" disabled={createMutation.isPending}>
          {createMutation.isPending ? 'Creating…' : 'Create invite'}
        </Button>
      </form>

      {error ? (
        <Alert tone="error" className="mt-4">
          {error}
        </Alert>
      ) : null}

      {created ? (
        <div className="mt-5 rounded-lg border border-emerald-200 bg-emerald-50 p-4">
          <p className="text-sm font-semibold text-emerald-900">
            Invite created for {created.email}
          </p>
          <p className="mt-1 text-xs text-emerald-800">
            Share this link now. The token is shown once and expires {formatDate(created.expiresAt)}.
          </p>
          <div className="mt-3 flex flex-col gap-2 sm:flex-row">
            <input
              readOnly
              value={inviteLink}
              className="min-w-0 flex-1 rounded-lg border border-emerald-200 bg-white px-3 py-2 text-xs text-slate-700"
              onFocus={(event) => event.currentTarget.select()}
            />
            <Button variant="secondary" onClick={copyLink}>
              {copied ? (
                <Check className="size-4" aria-hidden="true" />
              ) : (
                <Copy className="size-4" aria-hidden="true" />
              )}
              {copied ? 'Copied' : 'Copy link'}
            </Button>
          </div>
        </div>
      ) : null}

      <div className="mt-6 border-t border-slate-100 pt-5">
        <h3 className="text-xs font-semibold uppercase tracking-wide text-slate-400">
          Recent invites
        </h3>

        {invitesQuery.isPending ? <p className="mt-3 text-sm text-slate-500">Loading invites…</p> : null}
        {invitesQuery.isError ? (
          <p className="mt-3 text-sm text-red-600">Unable to load invites.</p>
        ) : null}

        {invitesQuery.data && invitesQuery.data.length > 0 ? (
          <ul className="mt-3 divide-y divide-slate-100">
            {invitesQuery.data.map((invite) => {
              const used = invite.status === 'USED'
              const expired = invite.status === 'EXPIRED'
              return (
                <li key={invite.id} className="flex flex-wrap items-center justify-between gap-2 py-3">
                  <div>
                    <p className="text-sm font-medium text-slate-800">{invite.email}</p>
                    <p className="text-xs text-slate-500">
                      Expires {formatDate(invite.expiresAt)}
                    </p>
                  </div>
                  <Badge tone={used ? 'neutral' : expired ? 'danger' : 'success'}>
                    {invite.status.toLowerCase()}
                  </Badge>
                </li>
              )
            })}
          </ul>
        ) : null}

        {invitesQuery.data && invitesQuery.data.length === 0 ? (
          <p className="mt-3 text-sm text-slate-500">No invites created yet.</p>
        ) : null}
      </div>
    </Card>
  )
}
