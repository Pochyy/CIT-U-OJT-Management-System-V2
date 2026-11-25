import { CheckCircle2, CircleDashed, ShieldCheck } from 'lucide-react'

import { Badge } from '@/shared/ui/Badge'
import { Card } from '@/shared/ui/Card'
import type { AuthUser, Role } from '@/shared/types/api'

const ROLE_LABEL: Record<Role, string> = {
  STUDENT: 'Student',
  COMPANY: 'Company',
  COORDINATOR: 'OJT Coordinator',
  ADMIN: 'Administrator',
}

export function PhaseOnePanel({
  user,
  nextSteps,
}: {
  user: AuthUser
  nextSteps: string[]
}) {
  const displayName =
    [user.firstName, user.lastName].filter(Boolean).join(' ') || user.email || 'Account'
  const identifier = user.studentNumber ?? user.email ?? '—'

  return (
    <div className="grid gap-5 lg:grid-cols-3">
      <Card>
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-xs font-semibold uppercase tracking-[0.16em] text-slate-400">
              Signed in
            </p>
            <h2 className="mt-2 text-lg font-bold text-slate-900">{displayName}</h2>
          </div>
          <Badge tone="brand">{ROLE_LABEL[user.role]}</Badge>
        </div>

        <dl className="mt-6 space-y-3 text-sm">
          <div className="flex items-center justify-between gap-4">
            <dt className="text-slate-500">Identifier</dt>
            <dd className="truncate font-medium text-slate-800">{identifier}</dd>
          </div>
          <div className="flex items-center justify-between gap-4">
            <dt className="text-slate-500">Account status</dt>
            <dd className="font-medium text-slate-800">{user.status.replaceAll('_', ' ')}</dd>
          </div>
          <div className="flex items-center justify-between gap-4">
            <dt className="text-slate-500">User ID</dt>
            <dd className="font-mono text-xs text-slate-600">#{user.id}</dd>
          </div>
        </dl>
      </Card>

      <Card>
        <div className="flex items-center gap-2">
          <span className="flex size-9 items-center justify-center rounded-lg bg-emerald-50 text-emerald-700">
            <ShieldCheck className="size-5" aria-hidden="true" />
          </span>
          <h2 className="text-base font-bold text-slate-900">Security foundation</h2>
        </div>

        <ul className="mt-5 space-y-3 text-sm text-slate-600">
          {[
            'JWT access token held in memory',
            'Rotating refresh token in an httpOnly cookie',
            'Role guard on every portal route',
            'Server-side authorization annotations',
            'Flyway-managed schema',
          ].map((item) => (
            <li key={item} className="flex items-start gap-2.5">
              <CheckCircle2 className="mt-0.5 size-4 shrink-0 text-emerald-600" aria-hidden="true" />
              {item}
            </li>
          ))}
        </ul>
      </Card>

      <Card>
        <div className="flex items-center gap-2">
          <span className="flex size-9 items-center justify-center rounded-lg bg-amber-50 text-amber-700">
            <CircleDashed className="size-5" aria-hidden="true" />
          </span>
          <h2 className="text-base font-bold text-slate-900">Next for this portal</h2>
        </div>

        <ol className="mt-5 space-y-3 text-sm text-slate-600">
          {nextSteps.map((step, index) => (
            <li key={step} className="flex items-start gap-2.5">
              <span className="mt-0.5 flex size-4 shrink-0 items-center justify-center rounded-full bg-slate-100 text-[10px] font-bold text-slate-500">
                {index + 1}
              </span>
              {step}
            </li>
          ))}
        </ol>
      </Card>
    </div>
  )
}
