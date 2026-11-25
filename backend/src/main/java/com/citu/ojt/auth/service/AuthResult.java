package com.citu.ojt.auth.service;

import com.citu.ojt.auth.api.UserSummary;

public record AuthResult(
        String accessToken,
        String refreshToken,
        long expiresIn,
        UserSummary user
) {
}
