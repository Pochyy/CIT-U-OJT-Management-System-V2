import { useQuery } from '@tanstack/react-query'
import { Search, Users } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'

import { getCoordinatorStudents } from '@/features/coordinator/api'
import { AccountStatusBadge, VerificationBadge } from '@/features/coordinator/components/StatusBadges'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Select } from '@/shared/ui/Select'
import { Spinner } from '@/shared/ui/Spinner'

export function CoordinatorStudentsPage() {
  const [search, setSearch] = useState('')
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState('')
  const [verification, setVerification] = useState('')
  const [page, setPage] = useState(0)

  const studentsQuery = useQuery({
    queryKey: ['coordinator', 'students', query, status, verification, page],
    queryFn: () =>
      getCoordinatorStudents({
        q: query || undefined,
        status: status || undefined,
        verification: verification || undefined,
        page,
        size: 20,
      }),
  })

  const data = studentsQuery.data

  return (
    <PortalShell
      title="Students"
      description="Search student accounts, review verification status, and open a student record for progress and placements."
    >
      <div className="space-y-5">
        <Card className="p-4">
          <form
            className="grid gap-3 lg:grid-cols-[1fr_180px_190px_auto]"
            onSubmit={(event) => {
              event.preventDefault()
              setPage(0)
              setQuery(search.trim())
            }}
          >
            <Input
              label="Search"
              placeholder="Student number, name, email, or program"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
            <Select
              label="Account status"
              value={status}
              onChange={(event) => {
                setStatus(event.target.value)
                setPage(0)
              }}
            >
              <option value="">All statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="SUSPENDED">Suspended</option>
              <option value="INACTIVE">Inactive</option>
              <option value="PENDING_VERIFICATION">Pending verification</option>
            </Select>
            <Select
              label="Documents"
              value={verification}
              onChange={(event) => {
                setVerification(event.target.value)
                setPage(0)
              }}
            >
              <option value="">All verification</option>
              <option value="PENDING">Pending</option>
              <option value="VERIFIED">Verified</option>
              <option value="REJECTED">Rejected</option>
            </Select>
            <div className="flex items-end">
              <Button type="submit" fullWidth>
                <Search className="size-4" aria-hidden="true" />
                Search
              </Button>
            </div>
          </form>
        </Card>

        {studentsQuery.isError ? (
          <Alert tone="error">Unable to load students. Refresh the page and try again.</Alert>
        ) : null}

        {studentsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading students…
          </div>
        ) : null}

        {!studentsQuery.isPending && !studentsQuery.isError && data?.content.length === 0 ? (
          <EmptyState
            icon={Users}
            title="No students found"
            description="Try a different search term or clear the filters."
          />
        ) : null}

        {data && data.content.length > 0 ? (
          <>
            <Card className="overflow-hidden p-0">
              <div className="overflow-x-auto">
                <table className="w-full min-w-[820px] text-left text-sm">
                  <thead className="bg-slate-50 text-[11px] uppercase tracking-wide text-slate-500">
                    <tr>
                      <th className="px-4 py-3 font-semibold">Student</th>
                      <th className="px-4 py-3 font-semibold">Program</th>
                      <th className="px-4 py-3 font-semibold">Account</th>
                      <th className="px-4 py-3 font-semibold">Documents</th>
                      <th className="px-4 py-3 text-right font-semibold">Record</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {data.content.map((student) => (
                      <tr key={student.id}>
                        <td className="px-4 py-4">
                          <p className="font-semibold text-slate-900">
                            {[student.firstName, student.lastName].filter(Boolean).join(' ') ||
                              student.studentNumber}
                          </p>
                          <p className="mt-0.5 text-xs text-slate-500">
                            {student.studentNumber}
                            {student.email ? ` · ${student.email}` : ''}
                          </p>
                        </td>
                        <td className="px-4 py-4">
                          <p className="text-slate-700">{student.program ?? '—'}</p>
                          <p className="mt-0.5 text-xs text-slate-500">
                            {student.yearLevel ? `Year ${student.yearLevel}` : 'Year not set'}
                            {student.department ? ` · ${student.department}` : ''}
                          </p>
                        </td>
                        <td className="px-4 py-4">
                          <AccountStatusBadge status={student.userStatus} />
                        </td>
                        <td className="px-4 py-4">
                          <VerificationBadge status={student.verificationStatus} />
                        </td>
                        <td className="px-4 py-4 text-right">
                          <Link
                            to={`/coordinator/students/${student.id}`}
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
            </Card>

            <div className="flex flex-wrap items-center justify-between gap-3 text-sm text-slate-500">
              <span>
                {data.totalElements} student{data.totalElements === 1 ? '' : 's'} · page{' '}
                {data.page + 1} of {Math.max(1, data.totalPages)}
              </span>
              <div className="flex gap-2">
                <Button
                  variant="secondary"
                  disabled={data.page === 0}
                  onClick={() => setPage((current) => Math.max(0, current - 1))}
                >
                  Previous
                </Button>
                <Button
                  variant="secondary"
                  disabled={data.page + 1 >= data.totalPages}
                  onClick={() => setPage((current) => current + 1)}
                >
                  Next
                </Button>
              </div>
            </div>
          </>
        ) : null}
      </div>
    </PortalShell>
  )
}
