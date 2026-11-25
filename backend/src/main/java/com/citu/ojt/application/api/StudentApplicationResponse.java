package com.citu.ojt.application.api;

import com.citu.ojt.application.domain.Application;

import java.time.LocalDateTime;

public record StudentApplicationResponse(
        Long id,
        Long internshipId,
        String positionTitle,
        String companyName,
        String status,
        String coverLetter,
        String notes,
        LocalDateTime appliedAt,
        LocalDateTime decidedAt
) {

    public static StudentApplicationResponse from(Application application) {
        return new StudentApplicationResponse(
                application.getId(),
                application.getInternship().getId(),
                application.getInternship().getPositionTitle(),
                application.getInternship().getCompany().getCompanyName(),
                application.getStatus().name(),
                application.getCoverLetter(),
                application.getNotes(),
                application.getAppliedAt(),
                application.getDecidedAt()
        );
    }
}
