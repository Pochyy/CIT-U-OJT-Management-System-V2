package com.citu.ojt.messaging.api;

import java.time.LocalDateTime;

public record MessageResponse(
        Long id,
        Long senderId,
        String senderName,
        String body,
        LocalDateTime sentAt,
        boolean read
) {
}
