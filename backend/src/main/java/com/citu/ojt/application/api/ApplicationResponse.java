package com.citu.ojt.application.api;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        Long internshipId,
        String positionTitle,
        Long studentId,
        String studentName,
        String studentNumber,
        String program,
        String email,
        String phone,
        String status,
        String coverLetter,
        String notes,
        LocalDateTime appliedAt,
        LocalDateTime decidedAt,
        String decidedBy
) {

    public static ApplicationResponse from(Application application) {
        StudentProfile student = application.getStudent();
        User user = student.getUser();
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();

        return new ApplicationResponse(
                application.getId(),
                application.getInternship().getId(),
                application.getInternship().getPositionTitle(),
                student.getId(),
                name.isBlank() ? "Student Applicant" : name,
                student.getStudentNumber(),
                student.getProgram(),
                user.getEmail(),
                student.getPhone(),
                application.getStatus().name(),
                application.getCoverLetter(),
                application.getNotes(),
                application.getAppliedAt(),
                application.getDecidedAt(),
                application.getDecidedBy() == null ? null : decidedByName(application.getDecidedBy())
        );
    }

    private static String decidedByName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isBlank() ? user.getEmail() : name;
    }
}
