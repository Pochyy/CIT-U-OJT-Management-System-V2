import type { NotificationItem } from '@/features/notifications/types'
import { apiFetch } from '@/shared/lib/http'

export function getNotifications(): Promise<NotificationItem[]> {
  return apiFetch<NotificationItem[]>('/notifications')
}

export function getUnreadCount(): Promise<{ count: number }> {
  return apiFetch<{ count: number }>('/notifications/unread-count')
}

export function markNotificationRead(id: number): Promise<NotificationItem> {
  return apiFetch<NotificationItem>(`/notifications/${id}/read`, { method: 'POST' })
}

export function markAllNotificationsRead(): Promise<void> {
  return apiFetch<void>('/notifications/read-all', { method: 'POST' })
}
