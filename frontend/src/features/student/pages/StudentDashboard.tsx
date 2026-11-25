import { useQuery } from '@tanstack/react-query'
import {
  Award,
  Bell,
  BriefcaseBusiness,
  CalendarCheck,
  ClipboardCheck,
  FileText,
  TrendingUp,
} from 'lucide-react'
import { Link } from 'react-router-dom'

import { useAuth } from '@/features/auth/auth-context'
import { getStudentDashboard } from '@/features/dashboard/api'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { StatCard } from '@/features/dashboard/components/StatCard'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Card } from '@/shared/ui/Card'
import { Spinner } from '@/shared/ui/Spinner'

const QUICK_LINKS = [
  { label: 'Browse opportunities', to: '/student/opportunities' },
  { label: 'My applications', to: '/student/applications' },
  { label: 'Requirements', to: '/student/requirements' },
  { label: 'Attendance', to: '/student/attendance' },
]

export function StudentDashboard() {
  const { user } = useAuth()
  const dashboardQuery = useQuery({ queryKey: ['dashboard', 'student'], queryFn: getStudentDashboard })

  if (!user) return null

  const data = dashboardQuery.data
  const progress = data?.progress
  const progressPercent = progress ? Math.min(100, progress.progressPercent) : 0

  return (
    <PortalShell
      title="Student dashboard"
      description="Your OJT progress, applications, requirements, and attendance at a glance."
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
            <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
              <StatCard
                label="OJT hours"
                value={progress ? `${progress.completedHours} / ${progress.requiredHours}` : 'Not placed'}
                hint={progress ? progress.positionTitle : 'Waiting for an accepted placement'}
                icon={TrendingUp}
                tone="brand"
                to="/student/attendance"
              />
              <StatCard
                label="Applications"
                value={data.applicationsTotal}
                hint={`${data.applicationsSubmitted} submitted · ${data.applicationsShortlisted} shortlisted · ${data.applicationsAccepted} accepted`}
                icon={FileText}
                tone="success"
                to="/student/applications"
              />
              <StatCard
                label="Requirements"
                value={`${data.documentsVerified} / ${data.documentsRequired}`}
                hint={`${data.documentsPending} pending review · ${data.documentsUploaded} uploaded`}
                icon={ClipboardCheck}
                tone={data.documentsPending > 0 ? 'warning' : 'success'}
                to="/student/requirements"
              />
              <StatCard
                label="Open opportunities"
                value={data.openPostings}
                hint="Open postings you can apply to"
                icon={BriefcaseBusiness}
                tone="brand"
                to="/student/opportunities"
              />
            </div>

            <div className="grid gap-5 lg:grid-cols-3">
              <Card className="lg:col-span-2">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h2 className="text-lg font-bold text-slate-900">Placement progress</h2>
                    <p className="mt-1 text-sm text-slate-500">
                      {progress
                        ? `${progress.companyName} · ${progress.positionTitle}`
                        : 'Your progress appears after a company accepts your application.'}
                    </p>
                  </div>
                  <Badge tone={data.verificationStatus === 'VERIFIED' ? 'success' : 'warning'}>
                    Requirements {data.verificationStatus.toLowerCase()}
                  </Badge>
                </div>

                {progress ? (
                  <>
                    <div className="mt-6 h-3 overflow-hidden rounded-full bg-slate-100">
                      <div
                        className="h-full rounded-full bg-brand-700 transition-all"
                        style={{ width: `${progressPercent}%` }}
                      />
                    </div>
                    <div className="mt-2 flex items-center justify-between text-xs text-slate-500">
                      <span>{progressPercent}% complete</span>
                      <span>{Math.max(0, progress.requiredHours - progress.completedHours).toFixed(1)} h remaining</span>
                    </div>
                    <dl className="mt-6 grid gap-4 text-sm sm:grid-cols-3">
                      <div>
                        <dt className="text-slate-500">Attendance rate</dt>
                        <dd className="mt-1 font-semibold text-slate-900">{progress.attendanceRate}%</dd>
                      </div>
                      <div>
                        <dt className="text-slate-500">Present / late</dt>
                        <dd className="mt-1 font-semibold text-slate-900">
                          {progress.presentDays} / {progress.lateDays}
                        </dd>
                      </div>
                      <div>
                        <dt className="text-slate-500">Derived absences</dt>
                        <dd className="mt-1 font-semibold text-slate-900">{progress.absentDays}</dd>
                      </div>
                    </dl>
                  </>
                ) : (
                  <p className="mt-5 rounded-lg border border-dashed border-slate-300 p-4 text-sm text-slate-500">
                    No accepted placement yet. Browse opportunities and submit an application.
                  </p>
                )}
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
                  <Link to="/student/notifications" className="font-semibold text-brand-800">
                    {data.unreadNotifications}
                  </Link>
                </div>
                <div className="mt-3 flex items-center justify-between text-sm">
                  <span className="flex items-center gap-2 text-slate-500">
                    <Award className="size-4" aria-hidden="true" />
                    Certificates
                  </span>
                  <Link to="/student/certificates" className="font-semibold text-brand-800">
                    {data.certificatesIssued}
                  </Link>
                </div>
              </Card>
            </div>

            <Card>
              <h2 className="flex items-center gap-2 text-base font-bold text-slate-900">
                <CalendarCheck className="size-4 text-brand-700" aria-hidden="true" />
                Attendance today
              </h2>
              <p className="mt-2 text-sm text-slate-500">
                {progress
                  ? `Today is ${progress.todayStatus.toLowerCase().replaceAll('_', ' ')}${
                      progress.todayTimeIn ? ` · Time in ${progress.todayTimeIn}` : ''
                    }${progress.todayTimeOut ? ` · Time out ${progress.todayTimeOut}` : ''}.`
                  : 'Attendance starts after your placement is accepted.'}
              </p>
            </Card>
          </>
        ) : null}
      </div>
    </PortalShell>
  )
}
