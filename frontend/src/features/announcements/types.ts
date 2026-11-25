export type AnnouncementAudience = 'ALL' | 'STUDENT' | 'COMPANY' | 'COORDINATOR'

export interface Announcement {
  id: number
  title: string
  body: string
  audience: AnnouncementAudience
  authorName: string
  publishedAt: string
  expiresAt: string | null
}

export interface AnnouncementInput {
  title: string
  body: string
  audience: AnnouncementAudience
  expiresAt: string | null
}
