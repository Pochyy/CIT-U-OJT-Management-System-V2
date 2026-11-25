import { zodResolver } from '@hookform/resolvers/zod'
import { useQuery } from '@tanstack/react-query'
import { GraduationCap, Link2, ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useSearchParams } from 'react-router-dom'

import {
  registerCompany,
  registerCoordinator,
  registerStudent,
  validateCoordinatorInvite,
} from '@/features/auth/api'
import {
  registerCompanySchema,
  registerCoordinatorSchema,
  registerStudentSchema,
  type RegisterCompanyInput,
  type RegisterCoordinatorInput,
  type RegisterStudentInput,
} from '@/features/auth/schemas'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Input } from '@/shared/ui/Input'

type Tab = 'student' | 'company' | 'coordinator'

const TABS: Array<{ id: Tab; label: string }> = [
  { id: 'student', label: 'Student' },
  { id: 'company', label: 'Company' },
  { id: 'coordinator', label: 'Coordinator invite' },
]

export function RegisterPage() {
  const [searchParams] = useSearchParams()
  const inviteParam = searchParams.get('invite') ?? ''
  const [tab, setTab] = useState<Tab>(inviteParam ? 'coordinator' : 'student')
  const [serverError, setServerError] = useState<string | null>(null)
  const [success, setSuccess] = useState<{ title: string; message: string } | null>(null)

  const inviteQuery = useQuery({
    queryKey: ['auth', 'invite', inviteParam],
    queryFn: () => validateCoordinatorInvite(inviteParam),
    enabled: Boolean(inviteParam),
    retry: false,
  })

  const studentForm = useForm<RegisterStudentInput>({
    resolver: zodResolver(registerStudentSchema),
    defaultValues: {
      studentNumber: '',
      email: '',
      firstName: '',
      lastName: '',
      studentPassword: '',
      confirmPassword: '',
      program: '',
      phone: '',
    },
  })

  const companyForm = useForm<RegisterCompanyInput>({
    resolver: zodResolver(registerCompanySchema),
    defaultValues: {
      companyName: '',
      email: '',
      firstName: '',
      lastName: '',
      companyPassword: '',
      confirmPassword: '',
      phone: '',
      address: '',
    },
  })

  const coordinatorForm = useForm<RegisterCoordinatorInput>({
    resolver: zodResolver(registerCoordinatorSchema),
    defaultValues: {
      inviteToken: inviteParam,
      firstName: '',
      lastName: '',
      coordinatorPassword: '',
      confirmPassword: '',
      department: '',
      program: '',
      employeeNumber: '',
    },
  })

  const selectTab = (next: Tab) => {
    setTab(next)
    setServerError(null)
    setSuccess(null)
  }

  const onStudentSubmit = studentForm.handleSubmit(async (values) => {
    setServerError(null)
    try {
      const { studentPassword, ...rest } = values
      await registerStudent({
        ...rest,
        email: values.email || undefined,
        password: studentPassword,
        program: values.program || undefined,
        phone: values.phone || undefined,
      })
      setSuccess({
        title: 'Student account created',
        message: values.email
          ? 'Check your email for a verification link, then sign in to upload your OJT requirements.'
          : 'Sign in to upload your OJT requirements and track verification status.',
      })
    } catch (error) {
      setServerError(error instanceof Error ? error.message : 'Unable to register this account.')
    }
  })

  const onCompanySubmit = companyForm.handleSubmit(async (values) => {
    setServerError(null)
    try {
      const { companyPassword, ...rest } = values
      await registerCompany({
        ...rest,
        password: companyPassword,
        phone: values.phone || undefined,
        address: values.address || undefined,
      })
      setSuccess({
        title: 'Company account created',
        message: 'Sign in to submit your business permit, MOA, and accreditation documents.',
      })
    } catch (error) {
      setServerError(error instanceof Error ? error.message : 'Unable to register this account.')
    }
  })

  const onCoordinatorSubmit = coordinatorForm.handleSubmit(async (values) => {
    setServerError(null)
    try {
      const { coordinatorPassword, ...rest } = values
      await registerCoordinator({
        ...rest,
        password: coordinatorPassword,
        department: values.department || undefined,
        program: values.program || undefined,
        employeeNumber: values.employeeNumber || undefined,
      })
      setSuccess({
        title: 'Coordinator account created',
        message: 'Your invite has been consumed. Sign in to open the verification queue.',
      })
    } catch (error) {
      setServerError(error instanceof Error ? error.message : 'Unable to register this account.')
    }
  })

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
            Already registered? Sign in
          </Link>
        </div>
      </header>

      <main className="mx-auto max-w-3xl px-4 py-10 sm:px-8">
        <div className="mb-8">
          <p className="text-xs font-semibold uppercase tracking-[0.18em] text-brand-700">
            Create account
          </p>
          <h1 className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
            Join the OJT workspace
          </h1>
          <p className="mt-2 max-w-xl text-sm leading-relaxed text-slate-500">
            Students and companies register directly. Coordinators join with a one-time invite
            issued by an existing coordinator.
          </p>
        </div>

        {inviteParam ? (
          <Alert tone={inviteQuery.isError ? 'error' : 'info'} className="mb-5">
            {inviteQuery.isError
              ? 'This invite is invalid, expired, or already used.'
              : inviteQuery.data
                ? `Invite for ${inviteQuery.data.email} — valid until ${formatDate(inviteQuery.data.expiresAt)}.`
                : 'Validating your coordinator invite…'}
          </Alert>
        ) : null}

        <div className="mb-5 flex flex-wrap gap-2">
          {TABS.map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => selectTab(item.id)}
              className={
                tab === item.id
                  ? 'rounded-lg bg-brand-800 px-4 py-2 text-sm font-semibold text-white'
                  : 'rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-600 hover:bg-slate-50'
              }
            >
              {item.label}
            </button>
          ))}
        </div>

        {success ? (
          <Card className="p-8 text-center">
            <span className="mx-auto flex size-12 items-center justify-center rounded-full bg-emerald-50 text-emerald-700">
              <ShieldCheck className="size-6" aria-hidden="true" />
            </span>
            <h2 className="mt-4 text-xl font-bold text-slate-900">{success.title}</h2>
            <p className="mx-auto mt-2 max-w-md text-sm leading-relaxed text-slate-500">
              {success.message}
            </p>
            <Link
              to="/login"
              className="mt-6 inline-flex rounded-lg bg-brand-800 px-5 py-2.5 text-sm font-semibold text-white hover:bg-brand-700"
            >
              Continue to sign in
            </Link>
          </Card>
        ) : (
          <Card className="p-6 sm:p-8">
            {serverError ? (
              <Alert tone="error" className="mb-5">
                {serverError}
              </Alert>
            ) : null}

            {tab === 'student' ? (
              <form className="space-y-5" onSubmit={onStudentSubmit} noValidate>
                <div>
                  <h2 className="text-lg font-bold text-slate-900">Student account</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Use the student number issued by CIT-U.
                  </p>
                </div>

                <Input
                  label="Student number"
                  placeholder="2026-0001"
                  error={studentForm.formState.errors.studentNumber?.message}
                  {...studentForm.register('studentNumber')}
                />

                <Input
                  label="Email (optional)"
                  type="email"
                  autoComplete="email"
                  placeholder="student@citu.edu"
                  hint="Used for password recovery and verification."
                  error={studentForm.formState.errors.email?.message}
                  {...studentForm.register('email')}
                />

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="First name"
                    error={studentForm.formState.errors.firstName?.message}
                    {...studentForm.register('firstName')}
                  />
                  <Input
                    label="Last name"
                    error={studentForm.formState.errors.lastName?.message}
                    {...studentForm.register('lastName')}
                  />
                </div>

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="Program (optional)"
                    placeholder="BS Information Technology"
                    error={studentForm.formState.errors.program?.message}
                    {...studentForm.register('program')}
                  />
                  <Input
                    label="Phone (optional)"
                    placeholder="+63 917 000 0000"
                    error={studentForm.formState.errors.phone?.message}
                    {...studentForm.register('phone')}
                  />
                </div>

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="Password"
                    type="password"
                    autoComplete="new-password"
                    hint="At least 10 characters with upper/lowercase, a number, and a symbol."
                    error={studentForm.formState.errors.studentPassword?.message}
                    {...studentForm.register('studentPassword')}
                  />
                  <Input
                    label="Confirm password"
                    type="password"
                    autoComplete="new-password"
                    error={studentForm.formState.errors.confirmPassword?.message}
                    {...studentForm.register('confirmPassword')}
                  />
                </div>

                <Button type="submit" fullWidth disabled={studentForm.formState.isSubmitting}>
                  {studentForm.formState.isSubmitting ? 'Creating account…' : 'Create student account'}
                </Button>
              </form>
            ) : null}

            {tab === 'company' ? (
              <form className="space-y-5" onSubmit={onCompanySubmit} noValidate>
                <div>
                  <h2 className="text-lg font-bold text-slate-900">Company account</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Verification documents are submitted after your first sign-in.
                  </p>
                </div>

                <Input
                  label="Company name"
                  placeholder="Acme Philippines"
                  error={companyForm.formState.errors.companyName?.message}
                  {...companyForm.register('companyName')}
                />

                <Input
                  label="Company email"
                  type="email"
                  autoComplete="email"
                  placeholder="hr@company.com"
                  error={companyForm.formState.errors.email?.message}
                  {...companyForm.register('email')}
                />

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="Contact first name"
                    error={companyForm.formState.errors.firstName?.message}
                    {...companyForm.register('firstName')}
                  />
                  <Input
                    label="Contact last name"
                    error={companyForm.formState.errors.lastName?.message}
                    {...companyForm.register('lastName')}
                  />
                </div>

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="Phone (optional)"
                    error={companyForm.formState.errors.phone?.message}
                    {...companyForm.register('phone')}
                  />
                  <Input
                    label="Address (optional)"
                    error={companyForm.formState.errors.address?.message}
                    {...companyForm.register('address')}
                  />
                </div>

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="Password"
                    type="password"
                    autoComplete="new-password"
                    hint="At least 10 characters with upper/lowercase, a number, and a symbol."
                    error={companyForm.formState.errors.companyPassword?.message}
                    {...companyForm.register('companyPassword')}
                  />
                  <Input
                    label="Confirm password"
                    type="password"
                    autoComplete="new-password"
                    error={companyForm.formState.errors.confirmPassword?.message}
                    {...companyForm.register('confirmPassword')}
                  />
                </div>

                <Button type="submit" fullWidth disabled={companyForm.formState.isSubmitting}>
                  {companyForm.formState.isSubmitting ? 'Creating account…' : 'Create company account'}
                </Button>
              </form>
            ) : null}

            {tab === 'coordinator' ? (
              <form className="space-y-5" onSubmit={onCoordinatorSubmit} noValidate>
                <div>
                  <h2 className="text-lg font-bold text-slate-900">Coordinator invite</h2>
                  <p className="mt-1 text-sm text-slate-500">
                    Invites expire after seven days and can only be used once.
                  </p>
                </div>

                <Input
                  label="Invite token"
                  placeholder="Paste the token from your invite link"
                  error={coordinatorForm.formState.errors.inviteToken?.message}
                  {...coordinatorForm.register('inviteToken')}
                />

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="First name"
                    error={coordinatorForm.formState.errors.firstName?.message}
                    {...coordinatorForm.register('firstName')}
                  />
                  <Input
                    label="Last name"
                    error={coordinatorForm.formState.errors.lastName?.message}
                    {...coordinatorForm.register('lastName')}
                  />
                </div>

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="Department (optional)"
                    placeholder="College of Computer Studies"
                    error={coordinatorForm.formState.errors.department?.message}
                    {...coordinatorForm.register('department')}
                  />
                  <Input
                    label="Employee number (optional)"
                    error={coordinatorForm.formState.errors.employeeNumber?.message}
                    {...coordinatorForm.register('employeeNumber')}
                  />
                </div>

                <div className="grid gap-5 sm:grid-cols-2">
                  <Input
                    label="Password"
                    type="password"
                    autoComplete="new-password"
                    hint="At least 10 characters with upper/lowercase, a number, and a symbol."
                    error={coordinatorForm.formState.errors.coordinatorPassword?.message}
                    {...coordinatorForm.register('coordinatorPassword')}
                  />
                  <Input
                    label="Confirm password"
                    type="password"
                    autoComplete="new-password"
                    error={coordinatorForm.formState.errors.confirmPassword?.message}
                    {...coordinatorForm.register('confirmPassword')}
                  />
                </div>

                <Button type="submit" fullWidth disabled={coordinatorForm.formState.isSubmitting}>
                  {coordinatorForm.formState.isSubmitting
                    ? 'Creating account…'
                    : 'Accept invite and create account'}
                </Button>
              </form>
            ) : null}
          </Card>
        )}

        <p className="mt-6 flex items-center justify-center gap-2 text-xs text-slate-500">
          <Link2 className="size-3.5" aria-hidden="true" />
          Coordinator invites are issued from the coordinator dashboard.
        </p>
      </main>
    </div>
  )
}
