package com.citu.ojt.auth.api;

import java.time.LocalDateTime;

public record InviteDetails(
        String email,
        LocalDateTime expiresAt
) {
}
