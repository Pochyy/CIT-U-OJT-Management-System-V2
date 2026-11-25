import { useQuery } from '@tanstack/react-query'
import {
  Activity,
  AlertTriangle,
  Award,
  BriefcaseBusiness,
  Building2,
  CalendarDays,
  FileText,
  ShieldCheck,
  Users,
} from 'lucide-react'
import { Link } from 'react-router-dom'

import { CoordinatorInviteCard } from '@/features/coordinator/components/CoordinatorInviteCard'
import { getCoordinatorDashboard } from '@/features/dashboard/api'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { StatCard } from '@/features/dashboard/components/StatCard'
import { formatDateTime } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function CoordinatorDashboard() {
  const dashboardQuery = useQuery({
    queryKey: ['dashboard', 'coordinator'],
    queryFn: getCoordinatorDashboard,
  })

  const data = dashboardQuery.data

  return (
    <PortalShell
      title="Coordinator dashboard"
      description="Verification backlog, active placements, at-risk students, and recent system activity."
    >
      <div className="space-y-6">
        {dashboardQuery.isError ? (
          <Alert tone="error">Unable to load the coordinator dashboard.</Alert>
        ) : null}

        {dashboardQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading the coordinator dashboard…
          </div>
        ) : null}

        {data ? (
          <>
            <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
              <StatCard
                label="Students"
                value={data.students}
                hint="Registered student accounts"
                icon={Users}
                to="/coordinator/students"
              />
              <StatCard
                label="Partner companies"
                value={data.companies}
                hint={`${data.pendingCompanies} awaiting verification`}
                icon={Building2}
                tone={data.pendingCompanies > 0 ? 'warning' : 'success'}
                to="/coordinator/companies"
              />
              <StatCard
                label="Documents pending"
                value={data.pendingDocuments}
                hint="Waiting for coordinator review"
                icon={FileText}
                tone={data.pendingDocuments > 0 ? 'warning' : 'success'}
                to="/coordinator/verification"
              />
              <StatCard
                label="Active placements"
                value={data.acceptedPlacements}
                hint={`${data.openPostings} open postings`}
                icon={BriefcaseBusiness}
                to="/coordinator/progress"
              />
              <StatCard
                label="Active term"
                value={data.activeTermName ?? 'None'}
                hint={`${data.activeEnrollments} active enrollments · ${data.supervisors} supervisors`}
                icon={CalendarDays}
                to="/coordinator/terms"
              />
            </div>

            <div className="grid gap-5 lg:grid-cols-3">
              <Card className="lg:col-span-2">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                      <AlertTriangle className="size-5 text-amber-600" aria-hidden="true" />
                      Students at risk
                    </h2>
                    <p className="mt-1 text-sm text-slate-500">
                      Accepted placements below 50% of required hours.
                    </p>
                  </div>
                  <Link
                    to="/coordinator/progress"
                    className="text-sm font-semibold text-brand-800 hover:text-brand-600"
                  >
                    Progress monitoring
                  </Link>
                </div>

                {data.atRisk.length === 0 ? (
                  <EmptyState
                    icon={ShieldCheck}
                    title="No at-risk placements"
                    description="Every accepted placement is at least halfway to its required hours."
                  />
                ) : (
                  <div className="mt-5 overflow-x-auto">
                    <table className="w-full min-w-[620px] text-left text-sm">
                      <thead className="text-[11px] uppercase tracking-wide text-slate-500">
                        <tr>
                          <th className="pb-3 font-semibold">Student</th>
                          <th className="pb-3 font-semibold">Company</th>
                          <th className="pb-3 font-semibold">Hours</th>
                          <th className="pb-3 text-right font-semibold">Open</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {data.atRisk.map((student) => (
                          <tr key={student.studentId}>
                            <td className="py-3">
                              <p className="font-semibold text-slate-900">{student.studentName}</p>
                              <p className="text-xs text-slate-500">{student.studentNumber}</p>
                            </td>
                            <td className="py-3">
                              <p className="text-slate-700">{student.companyName}</p>
                              <p className="text-xs text-slate-500">{student.positionTitle}</p>
                            </td>
                            <td className="py-3">
                              <p className="text-xs font-semibold text-slate-700">
                                {student.completedHours} / {student.requiredHours} h
                              </p>
                              <div className="mt-1 h-1.5 w-24 overflow-hidden rounded-full bg-slate-100">
                                <div
                                  className="h-full rounded-full bg-amber-500"
                                  style={{ width: `${Math.min(100, student.progressPercent)}%` }}
                                />
                              </div>
                            </td>
                            <td className="py-3 text-right">
                              <Link
                                to={`/coordinator/students/${student.studentId}`}
                                className="text-sm font-semibold text-brand-800 hover:text-brand-600"
                              >
                                View
                              </Link>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </Card>

              <Card>
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
                      <Activity className="size-5 text-brand-700" aria-hidden="true" />
                      Recent activity
                    </h2>
                    <p className="mt-1 text-sm text-slate-500">Latest audited actions.</p>
                  </div>
                  <Link
                    to="/coordinator/audit"
                    className="text-xs font-semibold text-brand-800 hover:text-brand-600"
                  >
                    View all
                  </Link>
                </div>
                <ul className="mt-4 space-y-3">
                  {data.recentActivity.length === 0 ? (
                    <li className="text-sm text-slate-500">No activity recorded yet.</li>
                  ) : null}
                  {data.recentActivity.map((entry) => (
                    <li key={entry.id} className="border-b border-slate-100 pb-3 last:border-0 last:pb-0">
                      <p className="text-sm font-semibold text-slate-800">
                        {entry.action.replaceAll('_', ' ')}
                      </p>
                      <p className="mt-0.5 text-xs text-slate-500">
                        {entry.actorName ?? 'System'} · {entry.entityType}
                        {entry.entityId ? ` #${entry.entityId}` : ''} · {formatDateTime(entry.createdAt)}
                      </p>
                    </li>
                  ))}
                </ul>
              </Card>
            </div>

            <div className="grid gap-5 sm:grid-cols-2">
              <StatCard
                label="Certificates issued"
                value={data.certificatesIssued}
                hint="Registry-wide"
                icon={Award}
                tone="success"
                to="/coordinator/audit"
              />
              <Card>
                <h2 className="text-base font-bold text-slate-900">Coordinator tools</h2>
                <div className="mt-3 flex flex-wrap gap-2">
                  <Link
                    to="/coordinator/terms"
                    className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    Academic terms
                  </Link>
                  <Link
                    to="/coordinator/students"
                    className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    Students
                  </Link>
                  <Link
                    to="/coordinator/companies"
                    className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    Companies
                  </Link>
                  <Link
                    to="/coordinator/audit"
                    className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    Audit log
                  </Link>
                </div>
              </Card>
            </div>

            <CoordinatorInviteCard />
          </>
        ) : null}
      </div>
    </PortalShell>
  )
}
