import { Loader2 } from 'lucide-react'

import { cn } from '@/shared/lib/cn'

export function Spinner({ className }: { className?: string }) {
  return <Loader2 className={cn('size-5 animate-spin', className)} aria-hidden="true" />
}

export function FullPageLoader({ label = 'Loading…' }: { label?: string }) {
  return (
    <div className="flex min-h-screen items-center justify-center gap-3 text-slate-600">
      <Spinner />
      <span className="text-sm font-medium">{label}</span>
    </div>
  )
}
