package com.citu.ojt.leave.api;

import com.citu.ojt.leave.domain.LeaveType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record LeaveCreateRequest(
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull LeaveType leaveType,
        @NotBlank @Size(max = 1000) String reason
) {
}
