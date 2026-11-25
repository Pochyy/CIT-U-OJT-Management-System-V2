package com.citu.ojt.internship.api;

import com.citu.ojt.internship.domain.Internship;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record InternshipResponse(
        Long id,
        Long companyId,
        String companyName,
        String positionTitle,
        String department,
        String description,
        List<String> requiredSkills,
        int totalSlots,
        int acceptedCount,
        BigDecimal requiredHours,
        String workSetup,
        LocalDate startDate,
        LocalDate deadline,
        String status,
        long applicationsCount,
        LocalDateTime createdAt
) {

    public static InternshipResponse from(Internship internship, long applicationsCount) {
        return new InternshipResponse(
                internship.getId(),
                internship.getCompany().getId(),
                internship.getCompany().getCompanyName(),
                internship.getPositionTitle(),
                internship.getDepartment(),
                internship.getDescription(),
                List.copyOf(internship.getRequiredSkills()),
                internship.getTotalSlots(),
                internship.getAcceptedCount(),
                internship.getRequiredHours(),
                internship.getWorkSetup(),
                internship.getStartDate(),
                internship.getDeadline(),
                internship.getStatus().name(),
                applicationsCount,
                internship.getCreatedAt()
        );
    }
}
