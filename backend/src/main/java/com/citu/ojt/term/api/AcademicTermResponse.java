package com.citu.ojt.term.api;

import com.citu.ojt.term.domain.AcademicTerm;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AcademicTermResponse(
        Long id,
        String name,
        String schoolYear,
        String semester,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal requiredHours,
        boolean active,
        LocalDateTime createdAt
) {

    public static AcademicTermResponse from(AcademicTerm term) {
        return new AcademicTermResponse(
                term.getId(),
                term.getName(),
                term.getSchoolYear(),
                term.getSemester().name(),
                term.getStartDate(),
                term.getEndDate(),
                term.getRequiredHours(),
                term.isActive(),
                term.getCreatedAt()
        );
    }
}
