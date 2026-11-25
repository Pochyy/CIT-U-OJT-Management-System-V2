package com.citu.ojt.application.api;

import com.citu.ojt.application.domain.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplicationDecisionRequest(
        @NotNull ApplicationStatus status,
        @Size(max = 2000) String notes
) {
}
