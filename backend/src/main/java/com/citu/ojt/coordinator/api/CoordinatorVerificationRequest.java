package com.citu.ojt.coordinator.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CoordinatorVerificationRequest(
        @NotBlank String status,
        @Size(max = 1000) String reason
) {
}
