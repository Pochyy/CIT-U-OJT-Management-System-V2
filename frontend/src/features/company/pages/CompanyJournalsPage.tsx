import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { NotebookPen } from 'lucide-react'
import { useState } from 'react'

import {
  getCompanyJournals,
  reviewCompanyJournal,
  type WeeklyJournal,
} from '@/features/attendance/supervision-api'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Input } from '@/shared/ui/Input'
import { Spinner } from '@/shared/ui/Spinner'

function JournalReviewCard({ journal }: { journal: WeeklyJournal }) {
  const queryClient = useQueryClient()
  const [notes, setNotes] = useState(journal.reviewNotes ?? '')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const reviewMutation = useMutation({
    mutationFn: () => reviewCompanyJournal(journal.id, notes || undefined),
    onSuccess: async () => {
      setMessage('Journal reviewed.')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['company', 'journals'] })
    },
    onError: (caught: Error) => {
      setMessage(null)
      setError(caught.message)
    },
  })

  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="font-semibold text-slate-900">{journal.studentName}</p>
          <p className="mt-0.5 text-sm text-slate-500">
            {journal.studentNumber} · {journal.positionTitle}
          </p>
          <p className="mt-1 text-xs text-slate-500">
            {formatDate(journal.weekStart)} – {formatDate(journal.weekEnd)}
          </p>
        </div>
        <Badge tone={journal.status === 'REVIEWED' ? 'success' : 'warning'}>
          {journal.status}
        </Badge>
      </div>
      <p className="mt-3 whitespace-pre-wrap rounded-lg bg-slate-50 p-3 text-sm text-slate-600">
        {journal.summary}
      </p>
      {message ? <Alert tone="success" className="mt-3">{message}</Alert> : null}
      {error ? <Alert tone="error" className="mt-3">{error}</Alert> : null}
      {journal.status !== 'REVIEWED' ? (
        <div className="mt-4 space-y-3">
          <Input
            label="Review notes (optional)"
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
          />
          <Button onClick={() => reviewMutation.mutate()} disabled={reviewMutation.isPending}>
            {reviewMutation.isPending ? 'Saving…' : 'Mark reviewed'}
          </Button>
        </div>
      ) : journal.reviewNotes ? (
        <p className="mt-3 text-xs text-slate-500">Review notes: {journal.reviewNotes}</p>
      ) : null}
    </Card>
  )
}

export function CompanyJournalsPage() {
  const journalsQuery = useQuery({ queryKey: ['company', 'journals'], queryFn: getCompanyJournals })
  const journals = journalsQuery.data ?? []

  return (
    <PortalShell
      title="Weekly journals"
      description="Review student reflections on tasks, skills, challenges, and next steps."
    >
      <div className="space-y-4">
        {journalsQuery.isError ? <Alert tone="error">Unable to load journals.</Alert> : null}
        {journalsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading journals…
          </div>
        ) : null}
        {!journalsQuery.isPending && !journalsQuery.isError && journals.length === 0 ? (
          <EmptyState
            icon={NotebookPen}
            title="No journals yet"
            description="Submitted student journals will appear here."
          />
        ) : null}
        {journals.map((journal) => (
          <JournalReviewCard key={journal.id} journal={journal} />
        ))}
      </div>
    </PortalShell>
  )
}
