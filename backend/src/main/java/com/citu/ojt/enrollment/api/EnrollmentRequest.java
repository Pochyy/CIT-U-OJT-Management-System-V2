package com.citu.ojt.enrollment.api;

import com.citu.ojt.enrollment.domain.EnrollmentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record EnrollmentRequest(
        @NotNull Long studentId,
        @DecimalMin("0.01") BigDecimal requiredHours,
        EnrollmentStatus status,
        @Size(max = 1000) String notes
) {
}
