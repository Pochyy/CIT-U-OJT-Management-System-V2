package com.citu.ojt.coordinator.api;

import java.time.LocalDateTime;

public record InviteView(
        Long id,
        String email,
        String status,
        LocalDateTime expiresAt,
        LocalDateTime usedAt,
        LocalDateTime createdAt
) {
}
