export interface Contact {
  id: number
  name: string
  email: string | null
  role: 'STUDENT' | 'COMPANY' | 'COORDINATOR' | 'ADMIN'
  subtitle: string
}

export interface ConversationSummary {
  id: number
  otherUserId: number | null
  otherName: string
  otherRole: string
  lastMessage: string | null
  lastMessageAt: string | null
  unreadCount: number
}

export interface MessageItem {
  id: number
  senderId: number
  senderName: string
  body: string
  sentAt: string
  read: boolean
}

export interface MessagePage {
  content: MessageItem[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}
