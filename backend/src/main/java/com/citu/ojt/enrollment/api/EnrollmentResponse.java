package com.citu.ojt.enrollment.api;

import com.citu.ojt.enrollment.domain.OjtEnrollment;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EnrollmentResponse(
        Long id,
        Long studentId,
        String studentName,
        String studentNumber,
        Long termId,
        String termName,
        BigDecimal requiredHours,
        String status,
        LocalDateTime enrolledAt,
        LocalDateTime approvedAt,
        String notes
) {

    public static EnrollmentResponse from(OjtEnrollment enrollment) {
        StudentProfile student = enrollment.getStudent();
        User user = student.getUser();
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();

        return new EnrollmentResponse(
                enrollment.getId(),
                student.getId(),
                name.isBlank() ? student.getStudentNumber() : name,
                student.getStudentNumber(),
                enrollment.getTerm().getId(),
                enrollment.getTerm().getName(),
                enrollment.getRequiredHours(),
                enrollment.getStatus().name(),
                enrollment.getEnrolledAt(),
                enrollment.getApprovedAt(),
                enrollment.getNotes()
        );
    }
}
