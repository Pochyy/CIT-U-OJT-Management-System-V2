import { GraduationCap } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'

import { Card } from '@/shared/ui/Card'

export function AuthShell({
  title,
  subtitle,
  children,
  footer,
}: {
  title: string
  subtitle: string
  children: ReactNode
  footer?: ReactNode
}) {
  return (
    <div className="min-h-screen bg-slate-100">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-4 sm:px-8">
          <Link to="/login" className="flex items-center gap-3">
            <span className="flex size-10 items-center justify-center rounded-xl bg-brand-800 text-white">
              <GraduationCap className="size-5" aria-hidden="true" />
            </span>
            <div>
              <p className="text-[10px] font-semibold tracking-[0.2em] text-brand-700">CIT-U</p>
              <p className="text-sm font-semibold text-slate-900">OJT Management System</p>
            </div>
          </Link>
          <Link to="/login" className="text-sm font-semibold text-brand-800 hover:text-brand-600">
            Back to sign in
          </Link>
        </div>
      </header>

      <main className="mx-auto flex max-w-md flex-col px-4 py-12 sm:px-0">
        <Card className="p-6 sm:p-8">
          <div className="space-y-1">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900">{title}</h1>
            <p className="text-sm leading-relaxed text-slate-500">{subtitle}</p>
          </div>
          <div className="mt-6">{children}</div>
        </Card>
        {footer ? <div className="mt-5 text-center text-xs text-slate-500">{footer}</div> : null}
      </main>
    </div>
  )
}
