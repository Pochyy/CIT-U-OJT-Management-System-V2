package com.citu.ojt.security;

import com.citu.ojt.user.domain.Role;

import java.security.Principal;

public record AuthPrincipal(Long userId, String email, Role role) implements Principal {

    @Override
    public String getName() {
        return String.valueOf(userId);
    }
}
