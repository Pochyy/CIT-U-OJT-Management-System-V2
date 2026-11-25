package com.citu.ojt.term.api;

import com.citu.ojt.term.domain.AcademicTerm;
import com.citu.ojt.term.domain.TermSemester;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AcademicTermRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 20) String schoolYear,
        @NotNull TermSemester semester,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @DecimalMin("0.01") BigDecimal requiredHours,
        boolean active
) {
}
