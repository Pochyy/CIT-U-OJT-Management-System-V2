package com.citu.ojt.auth.api;

import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

public record UserSummary(
        Long id,
        String email,
        boolean emailVerified,
        String firstName,
        String lastName,
        String role,
        String status,
        String studentNumber,
        Long companyId
) {

    public static UserSummary from(User user, StudentProfile student, CompanyProfile company) {
        return new UserSummary(
                user.getId(),
                user.getEmail(),
                user.getEmailVerifiedAt() != null,
                user.getFirstName(),
                user.getLastName(),
                user.getRole().name(),
                user.getStatus().name(),
                student == null ? null : student.getStudentNumber(),
                company == null ? null : company.getId()
        );
    }
}
