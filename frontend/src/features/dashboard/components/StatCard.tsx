import type { LucideIcon } from 'lucide-react'
import { Link } from 'react-router-dom'

import { Card } from '@/shared/ui/Card'

export function StatCard({
  label,
  value,
  hint,
  icon: Icon,
  to,
  tone = 'brand',
}: {
  label: string
  value: string | number
  hint?: string
  icon: LucideIcon
  to?: string
  tone?: 'brand' | 'success' | 'warning' | 'danger'
}) {
  const tones = {
    brand: 'bg-brand-50 text-brand-800',
    success: 'bg-emerald-50 text-emerald-700',
    warning: 'bg-amber-50 text-amber-700',
    danger: 'bg-red-50 text-red-700',
  }

  const content = (
    <Card className="h-full transition-shadow hover:shadow-md">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-[0.14em] text-slate-400">{label}</p>
          <p className="mt-2 text-2xl font-bold tracking-tight text-slate-900">{value}</p>
          {hint ? <p className="mt-1 text-xs text-slate-500">{hint}</p> : null}
        </div>
        <span className={`flex size-10 items-center justify-center rounded-lg ${tones[tone]}`}>
          <Icon className="size-5" aria-hidden="true" />
        </span>
      </div>
    </Card>
  )

  return to ? <Link to={to}>{content}</Link> : content
}
