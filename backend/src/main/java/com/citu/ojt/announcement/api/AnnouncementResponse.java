package com.citu.ojt.announcement.api;

import java.time.LocalDateTime;

public record AnnouncementResponse(
        Long id,
        String title,
        String body,
        String audience,
        String authorName,
        LocalDateTime publishedAt,
        LocalDateTime expiresAt
) {
}
