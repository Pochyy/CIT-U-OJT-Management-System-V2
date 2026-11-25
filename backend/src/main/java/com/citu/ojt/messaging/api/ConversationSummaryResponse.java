package com.citu.ojt.messaging.api;

import java.time.LocalDateTime;

public record ConversationSummaryResponse(
        Long id,
        Long otherUserId,
        String otherName,
        String otherRole,
        String lastMessage,
        LocalDateTime lastMessageAt,
        long unreadCount
) {
}
