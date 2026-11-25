package com.citu.ojt.coordinator.api;

import java.time.LocalDateTime;

public record InviteCreated(
        String email,
        String token,
        LocalDateTime expiresAt
) {
}
