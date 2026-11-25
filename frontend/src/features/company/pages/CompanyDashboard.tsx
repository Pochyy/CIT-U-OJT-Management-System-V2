import { useQuery } from '@tanstack/react-query'
import {
  Award,
  Bell,
  BriefcaseBusiness,
  ClipboardCheck,
  FileText,
  ShieldCheck,
  UserRound,
  Users,
} from 'lucide-react'
import { Link } from 'react-router-dom'

import { useAuth } from '@/features/auth/auth-context'
import { getCompanyDashboard } from '@/features/dashboard/api'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { StatCard } from '@/features/dashboard/components/StatCard'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Card } from '@/shared/ui/Card'
import { Spinner } from '@/shared/ui/Spinner'
import { formatDate } from '@/shared/lib/format'

const QUICK_LINKS = [
  { label: 'Manage postings', to: '/company/postings' },
  { label: 'Review applicants', to: '/company/applicants' },
  { label: 'OJT placements', to: '/company/placements' },
  { label: 'Company supervisors', to: '/company/supervisors' },
  { label: 'Verification documents', to: '/company/verification' },
  { label: 'Issue certificates', to: '/company/certificates' },
]

export function CompanyDashboard() {
  const { user } = useAuth()
  const dashboardQuery = useQuery({ queryKey: ['dashboard', 'company'], queryFn: getCompanyDashboard })

  if (!user) return null

  const data = dashboardQuery.data
  const pendingApplicants = data
    ? data.applicationsSubmitted + data.applicationsShortlisted
    : 0

  return (
    <PortalShell
      title="Company dashboard"
      description="Your hiring pipeline, verification status, and OJT placements at a glance."
    >
      <div className="space-y-6">
        {dashboardQuery.isError ? (
          <Alert tone="error">Unable to load your dashboard. Refresh the page and try again.</Alert>
        ) : null}

        {dashboardQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading your dashboard…
          </div>
        ) : null}

        {data ? (
          <>
            <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
              <StatCard
                label="Open postings"
                value={data.postingsOpen}
                hint={`${data.postingsDraft} drafts · ${data.postingsClosed} closed`}
                icon={BriefcaseBusiness}
                tone="brand"
                to="/company/postings"
              />
              <StatCard
                label="Applicants to review"
                value={pendingApplicants}
                hint={`${data.applicationsAccepted} accepted · ${data.applicationsRejected} rejected`}
                icon={Users}
                tone={pendingApplicants > 0 ? 'warning' : 'success'}
                to="/company/applicants"
              />
              <StatCard
                label="Slots filled"
                value={`${data.acceptedSlots} / ${data.totalSlots}`}
                hint="Across all postings"
                icon={ShieldCheck}
                tone="success"
                to="/company/postings"
              />
              <StatCard
                label="Documents pending"
                value={data.documentsPending}
                hint={`${data.documentsUploaded} of ${data.documentsRequired} uploaded`}
                icon={ClipboardCheck}
                tone={data.documentsPending > 0 ? 'warning' : 'success'}
                to="/company/verification"
              />
              <StatCard
                label="Active placements"
                value={data.activePlacements}
                hint={`${data.completedPlacements} completed`}
                icon={Users}
                tone="success"
                to="/company/placements"
              />
              <StatCard
                label="Supervisors"
                value={data.supervisors}
                hint="Assignable to placements"
                icon={UserRound}
                to="/company/supervisors"
              />
            </div>

            <div className="grid gap-5 lg:grid-cols-3">
              <Card className="lg:col-span-2">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h2 className="text-lg font-bold text-slate-900">Hiring pipeline</h2>
                    <p className="mt-1 text-sm text-slate-500">
                      Applications across all of your internship postings.
                    </p>
                  </div>
                  <Badge tone={data.verificationStatus === 'VERIFIED' ? 'success' : 'warning'}>
                    Company {data.verificationStatus.toLowerCase()}
                  </Badge>
                </div>

                <dl className="mt-6 grid gap-4 text-sm sm:grid-cols-3">
                  <div className="rounded-lg bg-slate-50 p-4">
                    <dt className="text-xs font-semibold uppercase tracking-wide text-slate-500">Submitted</dt>
                    <dd className="mt-2 text-2xl font-bold text-slate-900">{data.applicationsSubmitted}</dd>
                  </div>
                  <div className="rounded-lg bg-amber-50 p-4">
                    <dt className="text-xs font-semibold uppercase tracking-wide text-amber-700">Shortlisted</dt>
                    <dd className="mt-2 text-2xl font-bold text-amber-800">{data.applicationsShortlisted}</dd>
                  </div>
                  <div className="rounded-lg bg-emerald-50 p-4">
                    <dt className="text-xs font-semibold uppercase tracking-wide text-emerald-700">Accepted</dt>
                    <dd className="mt-2 text-2xl font-bold text-emerald-800">{data.applicationsAccepted}</dd>
                  </div>
                </dl>
                <p className="mt-4 text-xs text-slate-500">
                  {data.postingsTotal} total postings · {data.applicationsTotal} applications ·{' '}
                  {data.applicationsWithdrawn} withdrawn
                </p>
              </Card>

              <Card>
                <h2 className="text-lg font-bold text-slate-900">Quick actions</h2>
                <div className="mt-4 space-y-2">
                  {QUICK_LINKS.map((link) => (
                    <Link
                      key={link.to}
                      to={link.to}
                      className="flex items-center justify-between rounded-lg border border-slate-200 px-3 py-2.5 text-sm font-medium text-slate-700 hover:border-brand-300 hover:bg-brand-50"
                    >
                      {link.label}
                      <span aria-hidden="true">→</span>
                    </Link>
                  ))}
                </div>
                <div className="mt-5 flex items-center justify-between border-t border-slate-200 pt-4 text-sm">
                  <span className="flex items-center gap-2 text-slate-500">
                    <Bell className="size-4" aria-hidden="true" />
                    Unread notifications
                  </span>
                  <Link to="/company/notifications" className="font-semibold text-brand-800">
                    {data.unreadNotifications}
                  </Link>
                </div>
                <div className="mt-3 flex items-center justify-between text-sm">
                  <span className="flex items-center gap-2 text-slate-500">
                    <Award className="size-4" aria-hidden="true" />
                    Certificates issued
                  </span>
                  <Link to="/company/certificates" className="font-semibold text-brand-800">
                    {data.certificatesIssued}
                  </Link>
                </div>
              </Card>
            </div>

            <Card>
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
                    <FileText className="size-4 text-brand-700" aria-hidden="true" />
                    Verification snapshot
                  </h2>
                  <p className="mt-1 text-sm text-slate-500">
                    {data.documentsVerified} verified · {data.documentsPending} pending ·{' '}
                    {data.documentsRequired} required
                  </p>
                  <div className="mt-2 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                    <Badge
                      tone={
                        data.moaStatus === 'VALID'
                          ? 'success'
                          : data.moaStatus === 'NOT_SET'
                            ? 'warning'
                            : 'danger'
                      }
                    >
                      MOA {data.moaStatus.replaceAll('_', ' ').toLowerCase()}
                    </Badge>
                    <span>
                      {data.moaReference ?? 'No MOA reference'} · valid until{' '}
                      {formatDate(data.moaValidUntil)}
                    </span>
                  </div>
                </div>
                <Link
                  to="/company/verification"
                  className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Open documents
                </Link>
              </div>
            </Card>
          </>
        ) : null}
      </div>
    </PortalShell>
  )
}
