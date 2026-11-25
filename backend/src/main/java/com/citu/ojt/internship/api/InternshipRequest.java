package com.citu.ojt.internship.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InternshipRequest(
        @NotBlank @Size(max = 180) String positionTitle,
        @NotBlank @Size(max = 150) String department,
        @NotBlank @Size(max = 4000) String description,
        @NotEmpty @Size(max = 20) List<@NotBlank @Size(max = 100) String> requiredSkills,
        @NotNull @Min(1) @Max(1000) Integer totalSlots,
        @DecimalMin("0.0") @Digits(integer = 5, fraction = 2) BigDecimal requiredHours,
        @NotBlank @Size(max = 50) String workSetup,
        @NotNull LocalDate startDate,
        @NotNull LocalDate deadline
) {
}
