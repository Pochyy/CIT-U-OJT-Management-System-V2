package com.citu.ojt.coordinator.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InviteCreateRequest(
        @NotBlank @Email @Size(max = 255) String email
) {
}
