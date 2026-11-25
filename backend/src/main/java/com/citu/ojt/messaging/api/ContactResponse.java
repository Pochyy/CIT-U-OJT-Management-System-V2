package com.citu.ojt.messaging.api;

public record ContactResponse(
        Long id,
        String name,
        String email,
        String role,
        String subtitle
) {
}
