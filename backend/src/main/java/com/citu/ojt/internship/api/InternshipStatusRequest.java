package com.citu.ojt.internship.api;

import com.citu.ojt.internship.domain.InternshipStatus;
import jakarta.validation.constraints.NotNull;

public record InternshipStatusRequest(
        @NotNull InternshipStatus status
) {
}
