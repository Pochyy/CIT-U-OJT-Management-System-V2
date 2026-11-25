import { useQuery } from '@tanstack/react-query'
import { Activity } from 'lucide-react'
import { useState } from 'react'

import { getAuditLog, type AuditEntry } from '@/features/coordinator/api'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDateTime } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Spinner } from '@/shared/ui/Spinner'

function prettyJson(value: string | null): string {
  if (!value) return ''
  try {
    return JSON.stringify(JSON.parse(value), null, 2)
  } catch {
    return value
  }
}

function AuditRow({ entry }: { entry: AuditEntry }) {
  return (
    <div className="rounded-lg border border-slate-200 p-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-sm font-semibold text-slate-900">{entry.action.replaceAll('_', ' ')}</p>
          <p className="mt-1 text-xs text-slate-500">
            {entry.actorName ?? 'System'}
            {entry.actorEmail ? ` · ${entry.actorEmail}` : ''} · {formatDateTime(entry.createdAt)}
          </p>
        </div>
        <p className="text-xs font-semibold text-slate-600">
          {entry.entityType}
          {entry.entityId ? ` #${entry.entityId}` : ''}
        </p>
      </div>
      {entry.beforeJson || entry.afterJson ? (
        <details className="mt-3">
          <summary className="cursor-pointer text-xs font-semibold text-brand-800">
            View change details
          </summary>
          <div className="mt-3 grid gap-3 lg:grid-cols-2">
            {entry.beforeJson ? (
              <div>
                <p className="mb-1 text-[10px] font-bold uppercase tracking-wide text-slate-400">Before</p>
                <pre className="max-h-64 overflow-auto rounded-lg bg-slate-950 p-3 text-xs text-slate-100">
                  {prettyJson(entry.beforeJson)}
                </pre>
              </div>
            ) : null}
            {entry.afterJson ? (
              <div>
                <p className="mb-1 text-[10px] font-bold uppercase tracking-wide text-slate-400">After</p>
                <pre className="max-h-64 overflow-auto rounded-lg bg-slate-950 p-3 text-xs text-slate-100">
                  {prettyJson(entry.afterJson)}
                </pre>
              </div>
            ) : null}
          </div>
        </details>
      ) : null}
    </div>
  )
}

export function CoordinatorAuditPage() {
  const [action, setAction] = useState('')
  const [entityType, setEntityType] = useState('')
  const [actorId, setActorId] = useState('')
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [filters, setFilters] = useState({ action: '', entityType: '', actorId: '', from: '', to: '' })
  const [page, setPage] = useState(0)

  const auditQuery = useQuery({
    queryKey: ['coordinator', 'audit', filters, page],
    queryFn: () =>
      getAuditLog({
        action: filters.action || undefined,
        entityType: filters.entityType || undefined,
        actorId: filters.actorId ? Number(filters.actorId) : undefined,
        from: filters.from || undefined,
        to: filters.to || undefined,
        page,
        size: 25,
      }),
  })

  const data = auditQuery.data

  return (
    <PortalShell
      title="Audit log"
      description="Every sensitive action across verification, applications, attendance, certificates, announcements, and account management."
    >
      <div className="space-y-5">
        <Card className="p-4">
          <form
            className="grid gap-3 lg:grid-cols-[1fr_180px_140px_160px_160px_auto]"
            onSubmit={(event) => {
              event.preventDefault()
              setPage(0)
              setFilters({ action, entityType, actorId, from, to })
            }}
          >
            <Input
              label="Action"
              placeholder="DOCUMENT_REVIEW"
              value={action}
              onChange={(event) => setAction(event.target.value)}
            />
            <Input
              label="Entity type"
              placeholder="DOCUMENT"
              value={entityType}
              onChange={(event) => setEntityType(event.target.value)}
            />
            <Input
              label="Actor ID"
              inputMode="numeric"
              value={actorId}
              onChange={(event) => setActorId(event.target.value)}
            />
            <Input label="From" type="date" value={from} onChange={(event) => setFrom(event.target.value)} />
            <Input label="To" type="date" value={to} onChange={(event) => setTo(event.target.value)} />
            <div className="flex items-end">
              <Button type="submit" fullWidth>
                Filter
              </Button>
            </div>
          </form>
        </Card>

        {auditQuery.isError ? <Alert tone="error">Unable to load the audit log.</Alert> : null}

        {auditQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading audit entries…
          </div>
        ) : null}

        {!auditQuery.isPending && !auditQuery.isError && data?.content.length === 0 ? (
          <EmptyState
            icon={Activity}
            title="No audit entries"
            description="No actions match the selected filters."
          />
        ) : null}

        {data && data.content.length > 0 ? (
          <>
            <div className="space-y-3">
              {data.content.map((entry) => (
                <AuditRow key={entry.id} entry={entry} />
              ))}
            </div>
            <div className="flex flex-wrap items-center justify-between gap-3 text-sm text-slate-500">
              <span>
                {data.totalElements} entries · page {data.page + 1} of {Math.max(1, data.totalPages)}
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
