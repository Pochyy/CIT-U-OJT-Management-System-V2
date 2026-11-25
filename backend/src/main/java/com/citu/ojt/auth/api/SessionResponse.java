package com.citu.ojt.auth.api;

import java.time.LocalDateTime;

public record SessionResponse(
        String familyId,
        boolean current,
        String userAgent,
        String ipAddress,
        LocalDateTime startedAt,
        LocalDateTime lastUsedAt,
        LocalDateTime expiresAt
) {
}
