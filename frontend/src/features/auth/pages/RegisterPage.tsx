import { GraduationCap } from 'lucide-react'
import { Link } from 'react-router-dom'

import { Card } from '@/shared/ui/Card'

export function RegisterPage() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 px-4 py-10">
      <div className="w-full max-w-md">
        <div className="mb-8 flex items-center justify-center gap-3">
          <span className="flex size-11 items-center justify-center rounded-xl bg-brand-800 text-white">
            <GraduationCap className="size-6" aria-hidden="true" />
          </span>
          <div>
            <p className="text-xs font-semibold tracking-[0.2em] text-brand-700">CIT-U</p>
            <p className="text-sm font-semibold text-slate-900">OJT Management System</p>
          </div>
        </div>

        <Card className="p-8 text-center">
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Registration</h1>
          <p className="mt-3 text-sm leading-relaxed text-slate-500">
            Multi-role registration, verification uploads, and coordinator approval are part of
            Phase 2.
          </p>
          <Link
            to="/login"
            className="mt-6 inline-flex text-sm font-semibold text-brand-800 hover:text-brand-600"
          >
            Back to sign in
          </Link>
        </Card>
      </div>
    </div>
  )
}
