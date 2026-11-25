import { zodResolver } from '@hookform/resolvers/zod'
import { GraduationCap, LockKeyhole, ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'

import { useAuth } from '@/features/auth/auth-context'
import { loginSchema, type LoginInput } from '@/features/auth/schemas'
import { homeForRole } from '@/routes/paths'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Input } from '@/shared/ui/Input'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const [serverError, setServerError] = useState<string | null>(null)
  const statusMessage =
    searchParams.get('passwordChanged') === '1'
      ? 'Your password was changed. Sign in with your new password.'
      : searchParams.get('verified') === '1'
        ? 'Your email is verified. Sign in to continue.'
        : null

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginInput>({
    resolver: zodResolver(loginSchema),
    defaultValues: { login: '', password: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    setServerError(null)
    try {
      const user = await login(values)
      navigate(homeForRole(user.role), { replace: true })
    } catch (error) {
      setServerError(
        error instanceof Error ? error.message : 'Unable to sign in. Please try again.',
      )
    }
  })

  return (
    <div className="min-h-screen bg-slate-100 lg:grid lg:grid-cols-[1.1fr_1fr]">
      <aside className="relative hidden overflow-hidden bg-brand-800 p-12 text-white lg:flex lg:flex-col lg:justify-between">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_top_right,rgba(241,184,45,0.24),transparent_55%)]" />
        <div className="relative">
          <div className="flex items-center gap-3">
            <span className="flex size-11 items-center justify-center rounded-xl bg-white/10 ring-1 ring-white/20">
              <GraduationCap className="size-6" aria-hidden="true" />
            </span>
            <div>
              <p className="text-xs font-semibold tracking-[0.2em] text-brand-100">CIT-U</p>
              <p className="text-sm font-semibold">OJT Management System</p>
            </div>
          </div>

          <h1 className="mt-20 max-w-md text-4xl font-bold leading-tight">
            One workspace for students, companies, and coordinators.
          </h1>
          <p className="mt-5 max-w-md text-base leading-relaxed text-brand-100">
            Track internship placements, verification, attendance, and progress from a single
            secure portal.
          </p>
        </div>

        <ul className="relative space-y-4 text-sm text-brand-50">
          <li className="flex items-center gap-3">
            <ShieldCheck className="size-4 text-gold-400" aria-hidden="true" />
            Role-based access with short-lived sessions
          </li>
          <li className="flex items-center gap-3">
            <LockKeyhole className="size-4 text-gold-400" aria-hidden="true" />
            Refresh tokens stored in httpOnly cookies
          </li>
        </ul>
      </aside>

      <main className="flex min-h-screen items-center justify-center px-4 py-10 sm:px-8">
        <div className="w-full max-w-md">
          <div className="mb-8 flex items-center gap-3 lg:hidden">
            <span className="flex size-11 items-center justify-center rounded-xl bg-brand-800 text-white">
              <GraduationCap className="size-6" aria-hidden="true" />
            </span>
            <div>
              <p className="text-xs font-semibold tracking-[0.2em] text-brand-700">CIT-U</p>
              <p className="text-sm font-semibold text-slate-900">OJT Management System</p>
            </div>
          </div>

          <Card className="p-8">
            <div className="space-y-1">
              <h2 className="text-2xl font-bold tracking-tight text-slate-900">Welcome back</h2>
              <p className="text-sm text-slate-500">
                Sign in with your student number or account email.
              </p>
            </div>

            <form className="mt-8 space-y-5" onSubmit={onSubmit} noValidate>
              {statusMessage ? <Alert tone="success">{statusMessage}</Alert> : null}

              <Input
                label="Student number or email"
                autoComplete="username"
                placeholder="2026-0001 or name@citu.edu"
                error={errors.login?.message}
                {...register('login')}
              />

              <Input
                label="Password"
                type="password"
                autoComplete="current-password"
                placeholder="Enter your password"
                error={errors.password?.message}
                {...register('password')}
              />

              <div className="flex justify-end">
                <Link
                  to="/forgot-password"
                  className="text-xs font-semibold text-brand-800 hover:text-brand-600"
                >
                  Forgot password?
                </Link>
              </div>

              {serverError ? <Alert tone="error">{serverError}</Alert> : null}

              <Button type="submit" fullWidth disabled={isSubmitting}>
                {isSubmitting ? 'Signing in…' : 'Sign in'}
              </Button>
            </form>

            <p className="mt-6 text-center text-xs text-slate-500">
              New to the portal?{' '}
              <Link to="/register" className="font-semibold text-brand-800 hover:text-brand-600">
                Create an account
              </Link>
            </p>

            <p className="mt-2 text-center text-xs text-slate-500">
              Need to verify your email?{' '}
              <Link to="/verify-email" className="font-semibold text-brand-800 hover:text-brand-600">
                Resend a link
              </Link>
            </p>

            <p className="mt-2 text-center text-xs text-slate-500">
              Verifying a certificate?{' '}
              <Link
                to="/verify-certificate"
                className="font-semibold text-brand-800 hover:text-brand-600"
              >
                Check a code
              </Link>
            </p>
          </Card>
        </div>
      </main>
    </div>
  )
}
