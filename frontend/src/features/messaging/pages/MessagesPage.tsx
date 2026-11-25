import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { MessageSquarePlus, Send, Users } from 'lucide-react'
import { useEffect, useState } from 'react'

import { useAuth } from '@/features/auth/auth-context'
import {
  getContacts,
  getConversations,
  getMessages,
  markConversationRead,
  sendMessage,
  startConversation,
} from '@/features/messaging/api'
import type { Contact } from '@/features/messaging/types'
import { PortalShell } from '@/features/dashboard/PortalShell'
import { cn } from '@/shared/lib/cn'
import { formatDate } from '@/shared/lib/format'
import { Alert } from '@/shared/ui/Alert'
import { Badge } from '@/shared/ui/Badge'
import { Button } from '@/shared/ui/Button'
import { Card } from '@/shared/ui/Card'
import { EmptyState } from '@/shared/ui/EmptyState'
import { Spinner } from '@/shared/ui/Spinner'

export function MessagesPage() {
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [draft, setDraft] = useState('')
  const [newOpen, setNewOpen] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)

  const conversationsQuery = useQuery({
    queryKey: ['conversations'],
    queryFn: getConversations,
    refetchInterval: 8000,
  })

  const contactsQuery = useQuery({
    queryKey: ['contacts'],
    queryFn: getContacts,
  })

  const conversations = conversationsQuery.data ?? []
  const activeId = selectedId ?? conversations[0]?.id ?? null
  const activeConversation = conversations.find((conversation) => conversation.id === activeId) ?? null

  const messagesQuery = useQuery({
    queryKey: ['messages', activeId],
    queryFn: () => getMessages(activeId as number),
    enabled: activeId != null,
    refetchInterval: 5000,
  })

  const markReadMutation = useMutation({
    mutationFn: markConversationRead,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['conversations'] }),
  })

  useEffect(() => {
    if (activeId) {
      markReadMutation.mutate(activeId)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activeId, messagesQuery.data?.content.length])

  const sendMutation = useMutation({
    mutationFn: ({ conversationId, body }: { conversationId: number; body: string }) =>
      sendMessage(conversationId, body),
    onSuccess: async () => {
      setDraft('')
      setActionError(null)
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['messages', activeId] }),
        queryClient.invalidateQueries({ queryKey: ['conversations'] }),
      ])
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const startMutation = useMutation({
    mutationFn: ({ recipientUserId, message }: { recipientUserId: number; message: string }) =>
      startConversation(recipientUserId, message),
    onSuccess: async (conversation) => {
      setNewOpen(false)
      setSelectedId(conversation.id)
      setActionError(null)
      await queryClient.invalidateQueries({ queryKey: ['conversations'] })
    },
    onError: (error: Error) => setActionError(error.message),
  })

  const messages = messagesQuery.data?.content ?? []

  return (
    <PortalShell
      title="Messages"
      description="Conversations with your OJT coordinator, company, or applicants. Messages are private to their participants."
    >
      <div className="space-y-4">
        {actionError ? <Alert tone="error">{actionError}</Alert> : null}

        <div className="flex justify-end">
          <Button onClick={() => setNewOpen(true)}>
            <MessageSquarePlus className="size-4" aria-hidden="true" />
            New message
          </Button>
        </div>

        {conversationsQuery.isError || contactsQuery.isError ? (
          <Alert tone="error">Unable to load your conversations.</Alert>
        ) : null}

        {conversationsQuery.isPending ? (
          <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-500">
            <Spinner />
            Loading conversations…
          </div>
        ) : null}

        {!conversationsQuery.isPending && conversations.length === 0 ? (
          <EmptyState
            icon={Users}
            title="No conversations yet"
            description="Start a message with an OJT coordinator, your company, or an applicant."
          />
        ) : null}

        {conversations.length > 0 ? (
          <Card className="grid min-h-[520px] overflow-hidden p-0 md:grid-cols-[300px_1fr]">
            <div className="border-b border-slate-200 bg-slate-50/60 md:border-b-0 md:border-r">
              <div className="border-b border-slate-200 px-4 py-3">
                <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">
                  Conversations
                </p>
              </div>
              <div className="max-h-[520px] overflow-y-auto">
                {conversations.map((conversation) => (
                  <button
                    key={conversation.id}
                    type="button"
                    onClick={() => setSelectedId(conversation.id)}
                    className={cn(
                      'block w-full border-b border-slate-100 px-4 py-3 text-left transition-colors hover:bg-white',
                      conversation.id === activeId && 'bg-white',
                    )}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <p className="truncate text-sm font-semibold text-slate-900">
                        {conversation.otherName}
                      </p>
                      {conversation.unreadCount > 0 ? (
                        <Badge tone="brand">{conversation.unreadCount}</Badge>
                      ) : null}
                    </div>
                    <p className="mt-0.5 truncate text-xs text-slate-500">
                      {conversation.lastMessage ?? 'No messages yet'}
                    </p>
                    <p className="mt-1 text-[10px] uppercase tracking-wide text-slate-400">
                      {conversation.otherRole.toLowerCase()} · {formatDate(conversation.lastMessageAt)}
                    </p>
                  </button>
                ))}
              </div>
            </div>

            <div className="flex min-w-0 flex-col">
              {activeConversation ? (
                <>
                  <div className="flex items-center justify-between gap-3 border-b border-slate-200 px-5 py-4">
                    <div>
                      <p className="text-sm font-bold text-slate-900">
                        {activeConversation.otherName}
                      </p>
                      <p className="text-xs text-slate-500">
                        {activeConversation.otherRole.toLowerCase()}
                      </p>
                    </div>
                    {activeConversation.unreadCount > 0 ? (
                      <Badge tone="warning">{activeConversation.unreadCount} unread</Badge>
                    ) : null}
                  </div>

                  <div className="flex-1 space-y-3 overflow-y-auto px-5 py-5">
                    {messagesQuery.isPending ? (
                      <div className="flex items-center gap-2 text-sm text-slate-500">
                        <Spinner />
                        Loading messages…
                      </div>
                    ) : null}
                    {messages.length === 0 && !messagesQuery.isPending ? (
                      <p className="text-sm text-slate-500">
                        No messages yet. Say hello to start the conversation.
                      </p>
                    ) : null}
                    {messages.map((message) => {
                      const own = message.senderId === user?.id
                      return (
                        <div
                          key={message.id}
                          className={cn('flex', own ? 'justify-end' : 'justify-start')}
                        >
                          <div
                            className={cn(
                              'max-w-[80%] rounded-2xl px-4 py-2.5 text-sm leading-relaxed',
                              own
                                ? 'rounded-br-sm bg-brand-800 text-white'
                                : 'rounded-bl-sm bg-slate-100 text-slate-800',
                            )}
                          >
                            {!own ? (
                              <p className="mb-1 text-[10px] font-semibold uppercase tracking-wide opacity-70">
                                {message.senderName}
                              </p>
                            ) : null}
                            <p className="whitespace-pre-line">{message.body}</p>
                            <p
                              className={cn(
                                'mt-1 text-[10px]',
                                own ? 'text-white/60' : 'text-slate-400',
                              )}
                            >
                              {formatDate(message.sentAt)}
                            </p>
                          </div>
                        </div>
                      )
                    })}
                  </div>

                  <div className="border-t border-slate-200 p-4">
                    <div className="flex items-end gap-2">
                      <textarea
                        value={draft}
                        onChange={(event) => setDraft(event.target.value)}
                        rows={2}
                        maxLength={4000}
                        placeholder={`Message ${activeConversation.otherName}…`}
                        className="block flex-1 resize-none rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 shadow-sm focus:border-brand-600"
                      />
                      <Button
                        disabled={!draft.trim() || sendMutation.isPending}
                        onClick={() =>
                          activeId &&
                          sendMutation.mutate({ conversationId: activeId, body: draft.trim() })
                        }
                      >
                        <Send className="size-4" aria-hidden="true" />
                        Send
                      </Button>
                    </div>
                  </div>
                </>
              ) : null}
            </div>
          </Card>
        ) : null}
      </div>

      {newOpen ? (
        <NewConversationDialog
          contacts={contactsQuery.data ?? []}
          isSubmitting={startMutation.isPending}
          error={startMutation.error instanceof Error ? startMutation.error.message : null}
          onClose={() => {
            startMutation.reset()
            setNewOpen(false)
          }}
          onStart={(recipientUserId, message) =>
            startMutation.mutate({ recipientUserId, message })
          }
        />
      ) : null}
    </PortalShell>
  )
}

function NewConversationDialog({
  contacts,
  isSubmitting,
  error,
  onClose,
  onStart,
}: {
  contacts: Contact[]
  isSubmitting: boolean
  error: string | null
  onClose: () => void
  onStart: (recipientUserId: number, message: string) => void
}) {
  const [contactId, setContactId] = useState<number | null>(null)
  const [message, setMessage] = useState('')
  const selected = contacts.find((contact) => contact.id === contactId) ?? null

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/45 p-4 py-10"
      role="presentation"
      onClick={onClose}
    >
      <div
        className="w-full max-w-lg rounded-xl bg-white p-6 shadow-xl"
        role="dialog"
        aria-modal="true"
        aria-labelledby="new-message-title"
        onClick={(event) => event.stopPropagation()}
      >
        <h2 id="new-message-title" className="text-lg font-bold text-slate-900">
          New message
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Choose an allowed contact and send the first message.
        </p>

        {error ? (
          <Alert tone="error" className="mt-4">
            {error}
          </Alert>
        ) : null}

        <label htmlFor="contact" className="mt-5 block text-sm font-semibold text-slate-700">
          Contact
        </label>
        <select
          id="contact"
          value={contactId ?? ''}
          onChange={(event) => setContactId(event.target.value ? Number(event.target.value) : null)}
          className="mt-1.5 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
        >
          <option value="">Select a contact…</option>
          {contacts.map((contact) => (
            <option key={contact.id} value={contact.id}>
              {contact.name} — {contact.subtitle}
            </option>
          ))}
        </select>

        <label htmlFor="first-message" className="mt-4 block text-sm font-semibold text-slate-700">
          First message (optional)
        </label>
        <textarea
          id="first-message"
          value={message}
          onChange={(event) => setMessage(event.target.value)}
          rows={4}
          maxLength={4000}
          placeholder="Write a short introduction…"
          className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 shadow-sm focus:border-brand-600"
        />

        <div className="mt-6 flex justify-end gap-2">
          <Button variant="secondary" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            disabled={!selected || isSubmitting}
            onClick={() => selected && onStart(selected.id, message)}
          >
            {isSubmitting ? 'Starting…' : 'Start conversation'}
          </Button>
        </div>
      </div>
    </div>
  )
}
