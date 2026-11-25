import type { Announcement, AnnouncementInput } from '@/features/announcements/types'
import { apiFetch } from '@/shared/lib/http'

export function getAnnouncements(): Promise<Announcement[]> {
  return apiFetch<Announcement[]>('/announcements')
}

export function getManagedAnnouncements(): Promise<Announcement[]> {
  return apiFetch<Announcement[]>('/coordinator/announcements')
}

export function createAnnouncement(input: AnnouncementInput): Promise<Announcement> {
  return apiFetch<Announcement>('/coordinator/announcements', { method: 'POST', body: input })
}

export function updateAnnouncement(id: number, input: AnnouncementInput): Promise<Announcement> {
  return apiFetch<Announcement>(`/coordinator/announcements/${id}`, { method: 'PUT', body: input })
}

export function deleteAnnouncement(id: number): Promise<void> {
  return apiFetch<void>(`/coordinator/announcements/${id}`, { method: 'DELETE' })
}
