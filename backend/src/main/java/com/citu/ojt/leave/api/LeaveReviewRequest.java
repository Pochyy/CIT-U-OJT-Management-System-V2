package com.citu.ojt.leave.api;

import com.citu.ojt.leave.domain.LeaveStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LeaveReviewRequest(
        @NotNull LeaveStatus status,
        @Size(max = 1000) String notes
) {
}
