import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Megaphone, Plus, Trash2 } from 'lucide-react'
import { useState } from 'react'

import {
  createAnnouncement,
  deleteAnnouncement,
  getAnnouncements,
  getManagedAnnouncements,
} from '@/features/announcements/api'
import type { Announcement, AnnouncementAudience } from '@/features/announcements/types'
import { useAuth } from '@/features/auth/auth-context'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function AnnouncementsPage() {
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const isCoordinator = user?.role === 'COORDINATOR'
  const [title, setTitle] = useState('')
  const [body, setBody] = useState('')
  const [audience, setAudience] = useState<AnnouncementAudience>('ALL')
  const [expiresAt, setExpiresAt] = useState('')
  const [error, setError] = useState<string | null>(null)

  const announcementsQuery = useQuery({
    queryKey: ['announcements', isCoordinator ? 'managed' : 'visible'],
    queryFn: isCoordinator ? getManagedAnnouncements : getAnnouncements,
  })

  const createMutation = useMutation({
    mutationFn: createAnnouncement,
    onSuccess: async () => {
      setTitle('')
      setBody('')
      setAudience('ALL')
      setExpiresAt('')
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['announcements'] })
    },
    onError: (mutationError: Error) => setError(mutationError.message),
  })

  const deleteMutation = useMutation({
    mutationFn: deleteAnnouncement,
    onSuccess: async () => {
      setError(null)
      await queryClient.invalidateQueries({ queryKey: ['announcements'] })
    },
    onError: (mutationError: Error) => setError(mutationError.message),
  })

  const announcements = announcementsQuery.data ?? []

  return (
    <PortalShell
      title="Announcements"
      description={
        isCoordinator
          ? 'Publish updates to students, companies, or everyone. Expired announcements stop appearing in audience feeds.'
          : 'Official updates from the OJT coordinator.'
      }
    >
      <div className="space-y-5">
        {isCoordinator ? (
          <Card>
            <div className="flex items-center gap-2">
              <span className="flex size-9 items-center justify-center rounded-lg bg-brand-50 text-brand-800">
                <Plus className="size-4" aria-hidden="true" />
              </span>
              <h2 className="text-base font-bold text-slate-900">New announcement</h2>
            </div>

            <form
              className="mt-4 space-y-4"
              onSubmit={(event) => {
                event.preventDefault()
                if (!title.trim() || !body.trim()) {
                  setError('Title and body are required.')
                  return
                }
                setError(null)
                createMutation.mutate({
                  title: title.trim(),
                  body: body.trim(),
                  audience,
                  expiresAt: expiresAt ? `${expiresAt}:00` : null,
                })
              }}
            >
              <input
                value={title}
                onChange={(event) => setTitle(event.target.value)}
                placeholder="Announcement title"
                maxLength={200}
                className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
              />
              <textarea
                value={body}
                onChange={(event) => setBody(event.target.value)}
                rows={4}
                maxLength={4000}
                placeholder="Write the announcement…"
                className="block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900"
              />
              <div className="grid gap-4 sm:grid-cols-2">
                <label className="space-y-1 text-xs font-semibold text-slate-500">
                  Audience
                  <select
                    value={audience}
                    onChange={(event) => setAudience(event.target.value as AnnouncementAudience)}
                    className="block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-800"
                  >
                    <option value="ALL">Everyone</option>
                    <option value="STUDENT">Students</option>
                    <option value="COMPANY">Companies</option>
                    <option value="COORDINATOR">Coordinators</option>
                  </select>
                </label>
                <label className="space-y-1 text-xs font-semibold text-slate-500">
                  Expires (optional)
                  <input
                    type="datetime-local"
                    value={expiresAt}
                    onChange={(event) => setExpiresAt(event.target.value)}
                    className="block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-800"
                  />
                </label>
              </div>
              <div className="flex justify-end">
                <Button type="submit" disabled={createMutation.isPending}>
                  {createMutation.isPending ? 'Publishing…' : 'Publish announcement'}
                </Button>
              </div>
            </form>
          </Card>
        ) : null}

        {error ? <Alert tone="error">{error}</Alert> : null}
        {announcementsQuery.isError ? (
          <Alert tone="error">Unable to load announcements.</Alert>
        ) : null}

        {announcementsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading announcements…
          </div>
        ) : null}

        {!announcementsQuery.isPending && !announcementsQuery.isError && announcements.length === 0 ? (
          <EmptyState
            icon={Megaphone}
            title="No announcements"
            description={
              isCoordinator
                ? 'Publish an update to start the announcement feed.'
                : 'Coordinator updates will appear here.'
            }
          />
        ) : null}

        <div className="grid gap-4">
          {announcements.map((announcement) => (
            <AnnouncementCard
              key={announcement.id}
              announcement={announcement}
              canDelete={isCoordinator}
              deleting={deleteMutation.isPending}
              onDelete={() => deleteMutation.mutate(announcement.id)}
            />
          ))}
        </div>
      </div>
    </PortalShell>
  )
}

function AnnouncementCard({
  announcement,
  canDelete,
  deleting,
  onDelete,
}: {
  announcement: Announcement
  canDelete: boolean
  deleting: boolean
  onDelete: () => void
}) {
  return (
    <Card>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <h2 className="text-base font-bold text-slate-900">{announcement.title}</h2>
            <Badge tone="brand">{announcement.audience.toLowerCase()}</Badge>
          </div>
          <p className="mt-1 text-xs text-slate-400">
            {announcement.authorName} · {formatDate(announcement.publishedAt)}
            {announcement.expiresAt ? ` · expires ${formatDate(announcement.expiresAt)}` : ''}
          </p>
        </div>
        {canDelete ? (
          <Button
            variant="secondary"
            className="border-red-200 px-2.5 py-1.5 text-xs text-red-700 hover:bg-red-50"
            disabled={deleting}
            onClick={onDelete}
          >
            <Trash2 className="size-3.5" aria-hidden="true" />
            Delete
          </Button>
        ) : null}
      </div>
      <p className="mt-4 whitespace-pre-line text-sm leading-relaxed text-slate-600">
        {announcement.body}
      </p>
    </Card>
  )
}
