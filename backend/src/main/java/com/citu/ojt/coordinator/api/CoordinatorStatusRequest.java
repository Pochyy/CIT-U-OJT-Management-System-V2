package com.citu.ojt.coordinator.api;

import com.citu.ojt.user.domain.UserStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CoordinatorStatusRequest(
        @NotNull UserStatus status,
        @Size(max = 500) String reason
) {
}
