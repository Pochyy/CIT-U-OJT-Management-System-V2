package com.citu.ojt.timesheet.api;

import com.citu.ojt.timesheet.domain.TimesheetStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TimesheetReviewRequest(
        @NotNull TimesheetStatus status,
        @Size(max = 1000) String notes
) {
}
