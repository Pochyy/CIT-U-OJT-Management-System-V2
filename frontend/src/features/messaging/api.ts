import type {
  Contact,
  ConversationSummary,
  MessageItem,
  MessagePage,
} from '@/features/messaging/types'
import { apiFetch } from '@/shared/lib/http'

export function getContacts(): Promise<Contact[]> {
  return apiFetch<Contact[]>('/messages/contacts')
}

export function getConversations(): Promise<ConversationSummary[]> {
  return apiFetch<ConversationSummary[]>('/messages/conversations')
}

export function startConversation(
  recipientUserId: number,
  message: string,
): Promise<ConversationSummary> {
  return apiFetch<ConversationSummary>('/messages/conversations', {
    method: 'POST',
    body: { recipientUserId, message: message || undefined },
  })
}

export function getMessages(conversationId: number): Promise<MessagePage> {
  return apiFetch<MessagePage>(`/messages/conversations/${conversationId}/messages?page=0&size=100`)
}

export function sendMessage(conversationId: number, body: string): Promise<MessageItem> {
  return apiFetch<MessageItem>(`/messages/conversations/${conversationId}/messages`, {
    method: 'POST',
    body: { body },
  })
}

export function markConversationRead(conversationId: number): Promise<void> {
  return apiFetch<void>(`/messages/conversations/${conversationId}/read`, { method: 'POST' })
}
