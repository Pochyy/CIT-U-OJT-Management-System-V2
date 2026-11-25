import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Bell, CheckCheck } from 'lucide-react'
import { useState } from 'react'

import { PortalShell } from '@/features/dashboard/PortalShell'
import {
  getNotifications,
  getUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
} from '@/features/notifications/api'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function NotificationsPage() {
  const queryClient = useQueryClient()
  const [actionError, setActionError] = useState<string | null>(null)

  const notificationsQuery = useQuery({
    queryKey: ['notifications'],
    queryFn: getNotifications,
  })

  const unreadQuery = useQuery({
    queryKey: ['notifications', 'unread'],
    queryFn: getUnreadCount,
  })

  const refresh = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['notifications'] }),
      queryClient.invalidateQueries({ queryKey: ['notifications', 'unread'] }),
    ])
  }

  const readMutation = useMutation({
    mutationFn: markNotificationRead,
    onSuccess: refresh,
    onError: (error: Error) => setActionError(error.message),
  })

  const readAllMutation = useMutation({
    mutationFn: markAllNotificationsRead,
    onSuccess: refresh,
    onError: (error: Error) => setActionError(error.message),
  })

  const notifications = notificationsQuery.data ?? []
  const unread = unreadQuery.data?.count ?? 0

  return (
    <PortalShell
      title="Notifications"
      description="Application updates, verification decisions, and other OJT activity addressed to your account."
    >
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <p className="text-sm text-slate-500">
            {unread > 0 ? `${unread} unread` : 'All caught up'}
          </p>
          <Button
            variant="secondary"
            disabled={unread === 0 || readAllMutation.isPending}
            onClick={() => readAllMutation.mutate()}
          >
            <CheckCheck className="size-4" aria-hidden="true" />
            Mark all as read
          </Button>
        </div>

        {actionError ? <Alert tone="error">{actionError}</Alert> : null}
        {notificationsQuery.isError ? (
          <Alert tone="error">Unable to load notifications.</Alert>
        ) : null}

        {notificationsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading notifications…
          </div>
        ) : null}

        {!notificationsQuery.isPending && notifications.length === 0 ? (
          <EmptyState
            icon={Bell}
            title="No notifications"
            description="Application updates and review decisions will appear here."
          />
        ) : null}

        <div className="grid gap-3">
          {notifications.map((notification) => (
            <Card
              key={notification.id}
              className={notification.read ? 'p-4 opacity-75' : 'border-brand-200 p-4'}
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-sm font-bold text-slate-900">{notification.title}</h2>
                    {!notification.read ? <Badge tone="brand">unread</Badge> : null}
                  </div>
                  <p className="mt-1 text-sm leading-relaxed text-slate-600">{notification.body}</p>
                  <p className="mt-2 text-xs text-slate-400">{formatDate(notification.createdAt)}</p>
                </div>
                {!notification.read ? (
                  <Button
                    variant="secondary"
                    className="px-2.5 py-1.5 text-xs"
                    disabled={readMutation.isPending}
                    onClick={() => readMutation.mutate(notification.id)}
                  >
                    Mark read
                  </Button>
                ) : null}
              </div>
            </Card>
          ))}
        </div>
      </div>
    </PortalShell>
  )
}
