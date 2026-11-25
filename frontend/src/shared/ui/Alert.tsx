import { AlertCircle, CheckCircle2, Info } from 'lucide-react'
import type { ReactNode } from 'react'

import { cn } from '@/shared/lib/cn'

type Tone = 'error' | 'success' | 'info'

interface AlertProps {
  tone?: Tone
  title?: string
  children: ReactNode
  className?: string
}

const tones: Record<Tone, { container: string; icon: typeof AlertCircle }> = {
  error: { container: 'border-red-200 bg-red-50 text-red-800', icon: AlertCircle },
  success: { container: 'border-emerald-200 bg-emerald-50 text-emerald-800', icon: CheckCircle2 },
  info: { container: 'border-sky-200 bg-sky-50 text-sky-800', icon: Info },
}

export function Alert({ tone = 'info', title, children, className }: AlertProps) {
  const { container, icon: Icon } = tones[tone]

  return (
    <div
      role={tone === 'error' ? 'alert' : 'status'}
      className={cn('flex gap-3 rounded-lg border p-3.5 text-sm', container, className)}
    >
      <Icon className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
      <div className="space-y-1">
        {title ? <p className="font-semibold">{title}</p> : null}
        <div>{children}</div>
      </div>
    </div>
  )
}
