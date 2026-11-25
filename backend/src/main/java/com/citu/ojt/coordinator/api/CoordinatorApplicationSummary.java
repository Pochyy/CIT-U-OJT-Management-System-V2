package com.citu.ojt.coordinator.api;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

import java.time.LocalDateTime;

public record CoordinatorApplicationSummary(
        Long id,
        String positionTitle,
        String companyName,
        String studentName,
        String studentNumber,
        String status,
        String notes,
        LocalDateTime appliedAt,
        LocalDateTime decidedAt
) {

    public static CoordinatorApplicationSummary from(Application application) {
        StudentProfile student = application.getStudent();
        User user = student.getUser();
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();

        return new CoordinatorApplicationSummary(
                application.getId(),
                application.getInternship().getPositionTitle(),
                application.getInternship().getCompany().getCompanyName(),
                name.isBlank() ? student.getStudentNumber() : name,
                student.getStudentNumber(),
                application.getStatus().name(),
                application.getNotes(),
                application.getAppliedAt(),
                application.getDecidedAt()
        );
    }
}
