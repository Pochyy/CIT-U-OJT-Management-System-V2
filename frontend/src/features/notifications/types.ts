export interface NotificationItem {
  id: number
  type: string
  title: string
  body: string
  entityType: string | null
  entityId: number | null
  read: boolean
  createdAt: string
}
