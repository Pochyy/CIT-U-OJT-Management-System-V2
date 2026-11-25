package com.citu.ojt.notification.api;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        String type,
        String title,
        String body,
        String entityType,
        Long entityId,
        boolean read,
        LocalDateTime createdAt
) {
}
