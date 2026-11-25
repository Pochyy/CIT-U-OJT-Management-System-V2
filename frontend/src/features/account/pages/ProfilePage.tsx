import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'

import { getProfile, updateProfile, type Profile } from '@/features/account/api'
import { useAuth } from '@/features/auth/auth-context'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { Input } from '@/shared/ui/Input'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'
import { Textarea } from '@/shared/ui/Textarea'

interface FormValues {
  firstName: string
  lastName: string
  email: string
  program: string
  yearLevel: string
  department: string
  phone: string
  companyName: string
  industry: string
  companySize: string
  website: string
  address: string
  about: string
}

function toFormValues(profile: Profile): FormValues {
  return {
    firstName: profile.firstName ?? '',
    lastName: profile.lastName ?? '',
    email: profile.email ?? '',
    program: profile.student?.program ?? profile.coordinator?.program ?? '',
    yearLevel: profile.student?.yearLevel ? String(profile.student.yearLevel) : '',
    department: profile.student?.department ?? profile.coordinator?.department ?? '',
    phone: profile.student?.phone ?? profile.company?.phone ?? '',
    companyName: profile.company?.companyName ?? '',
    industry: profile.company?.industry ?? '',
    companySize: profile.company?.companySize ?? '',
    website: profile.company?.website ?? '',
    address: profile.company?.address ?? '',
    about: profile.company?.about ?? '',
  }
}

function optional(value: string | undefined): string | undefined {
  return value === undefined || value.trim() === '' ? undefined : value.trim()
}

export function ProfilePage() {
  const { refresh } = useAuth()
  const queryClient = useQueryClient()
  const [saved, setSaved] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const profileQuery = useQuery({ queryKey: ['profile'], queryFn: getProfile })
  const { register, handleSubmit, reset, formState } = useForm<FormValues>({
    defaultValues: toFormValues({
      id: 0,
      email: null,
      emailVerified: false,
      firstName: null,
      lastName: null,
      role: 'STUDENT',
      status: 'ACTIVE',
      student: null,
      company: null,
      coordinator: null,
    }),
  })

  useEffect(() => {
    if (profileQuery.data) {
      reset(toFormValues(profileQuery.data))
    }
  }, [profileQuery.data, reset])

  const saveMutation = useMutation({
    mutationFn: (values: FormValues) =>
      updateProfile({
        firstName: values.firstName,
        lastName: values.lastName,
        email: optional(values.email),
        program: optional(values.program),
        yearLevel: values.yearLevel ? Number(values.yearLevel) : undefined,
        department: optional(values.department),
        phone: optional(values.phone),
        companyName: optional(values.companyName),
        industry: optional(values.industry),
        companySize: optional(values.companySize),
        website: optional(values.website),
        address: optional(values.address),
        about: optional(values.about),
      }),
    onSuccess: async (profile) => {
      queryClient.setQueryData(['profile'], profile)
      reset(toFormValues(profile))
      setSaved(true)
      setError(null)
      await refresh()
    },
    onError: (caught: Error) => {
      setSaved(false)
      setError(caught.message)
    },
  })

  const onSubmit = handleSubmit((values) => {
    setSaved(false)
    setError(null)
    saveMutation.mutate(values)
  })

  if (profileQuery.isLoading) {
    return (
      <PortalShell title="Profile" description="Manage your account details.">
        <div className="flex items-center gap-3 text-sm text-slate-600">
          <Spinner />
          Loading your profile…
        </div>
      </PortalShell>
    )
  }

  if (profileQuery.isError || !profileQuery.data) {
    return (
      <PortalShell title="Profile" description="Manage your account details.">
        <Alert tone="error">Unable to load your profile. Refresh the page and try again.</Alert>
      </PortalShell>
    )
  }

  const profile = profileQuery.data
  const isStudent = profile.role === 'STUDENT'
  const isCompany = profile.role === 'COMPANY'
  const isCoordinator = profile.role === 'COORDINATOR'
  const emailReadOnly = Boolean(profile.email)

  return (
    <PortalShell
      title="Profile"
      description="Keep your contact and program details current. Your role and verification status are managed by CIT-U."
    >
      <div className="space-y-5">
        {saved ? <Alert tone="success">Your profile has been updated.</Alert> : null}
        {error ? <Alert tone="error">{error}</Alert> : null}

        <Card>
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 className="text-lg font-bold text-slate-900">Account</h2>
              <p className="mt-1 text-sm text-slate-500">
                {profile.role.toLowerCase()} account · {profile.status.replaceAll('_', ' ')}
              </p>
            </div>
            <Badge tone={profile.emailVerified ? 'success' : 'warning'}>
              {profile.emailVerified ? 'Email verified' : 'Email not verified'}
            </Badge>
          </div>

          <form className="mt-5 space-y-5" onSubmit={onSubmit} noValidate>
            <div className="grid gap-5 sm:grid-cols-2">
              <Input
                label="First name"
                autoComplete="given-name"
                error={formState.errors.firstName?.message}
                {...register('firstName', { required: 'First name is required.' })}
              />
              <Input
                label="Last name"
                autoComplete="family-name"
                error={formState.errors.lastName?.message}
                {...register('lastName', { required: 'Last name is required.' })}
              />
            </div>

            <Input
              label={emailReadOnly ? 'Account email' : 'Email (for password recovery)'}
              type="email"
              autoComplete="email"
              disabled={emailReadOnly}
              hint={
                emailReadOnly
                  ? 'Contact your coordinator if this email is incorrect.'
                  : 'Adding an email lets you reset your password.'
              }
              {...register('email')}
            />

            {isStudent ? (
              <>
                <div className="grid gap-5 sm:grid-cols-2">
                  <Input label="Student number" value={profile.student?.studentNumber ?? ''} disabled readOnly />
                  <Input label="Program" {...register('program')} />
                </div>
                <div className="grid gap-5 sm:grid-cols-2">
                  <Select label="Year level" {...register('yearLevel')}>
                    <option value="">Not set</option>
                    {[1, 2, 3, 4, 5, 6].map((year) => (
                      <option key={year} value={year}>
                        Year {year}
                      </option>
                    ))}
                  </Select>
                  <Input label="Department" {...register('department')} />
                </div>
                <div className="grid gap-5 sm:grid-cols-2">
                  <Input label="Phone" autoComplete="tel" {...register('phone')} />
                  <div className="flex flex-col justify-end gap-1.5">
                    <span className="text-sm font-semibold text-slate-700">Document verification</span>
                    <Badge
                      tone={
                        profile.student?.verificationStatus === 'VERIFIED'
                          ? 'success'
                          : profile.student?.verificationStatus === 'REJECTED'
                            ? 'danger'
                            : 'warning'
                      }
                    >
                      {profile.student?.verificationStatus ?? 'PENDING'}
                    </Badge>
                  </div>
                </div>
              </>
            ) : null}

            {isCompany ? (
              <>
                <Input
                  label="Company name"
                  error={formState.errors.companyName?.message}
                  {...register('companyName', { required: 'Company name is required.' })}
                />
                <div className="grid gap-5 sm:grid-cols-2">
                  <Input label="Industry" {...register('industry')} />
                  <Input label="Company size" {...register('companySize')} />
                </div>
                <div className="grid gap-5 sm:grid-cols-2">
                  <Input label="Website" type="url" placeholder="https://example.com" {...register('website')} />
                  <Input label="Phone" autoComplete="tel" {...register('phone')} />
                </div>
                <Input label="Address" {...register('address')} />
                <Textarea label="About the company" {...register('about')} />
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-slate-700">Document verification</span>
                  <Badge
                    tone={
                      profile.company?.verificationStatus === 'VERIFIED'
                        ? 'success'
                        : profile.company?.verificationStatus === 'REJECTED'
                          ? 'danger'
                          : 'warning'
                    }
                  >
                    {profile.company?.verificationStatus ?? 'PENDING'}
                  </Badge>
                </div>
              </>
            ) : null}

            {isCoordinator ? (
              <>
                <div className="grid gap-5 sm:grid-cols-2">
                  <Input label="Employee number" value={profile.coordinator?.employeeNumber ?? ''} disabled readOnly />
                  <Input label="Campus" value={profile.coordinator?.campus ?? ''} disabled readOnly />
                </div>
                <div className="grid gap-5 sm:grid-cols-2">
                  <Input label="Department" {...register('department')} />
                  <Input label="Program" {...register('program')} />
                </div>
                <Input label="Office hours" value={profile.coordinator?.officeHours ?? ''} disabled readOnly />
              </>
            ) : null}

            {profile.student?.verifiedAt ? (
              <p className="text-xs text-slate-500">
                Documents verified on {formatDate(profile.student.verifiedAt)}.
              </p>
            ) : null}

            <Button type="submit" disabled={saveMutation.isPending}>
              {saveMutation.isPending ? 'Saving…' : 'Save profile'}
            </Button>
          </form>
        </Card>
      </div>
    </PortalShell>
  )
}
