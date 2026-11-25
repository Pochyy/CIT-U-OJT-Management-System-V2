package com.citu.ojt.coordinator.api;

import com.citu.ojt.student.domain.StudentProfile;

import java.time.LocalDateTime;

public record CoordinatorStudentRow(
        Long id,
        Long userId,
        String studentNumber,
        String firstName,
        String lastName,
        String email,
        String program,
        Integer yearLevel,
        String department,
        String phone,
        String userStatus,
        String verificationStatus,
        LocalDateTime createdAt
) {

    public static CoordinatorStudentRow from(StudentProfile student) {
        return new CoordinatorStudentRow(
                student.getId(),
                student.getUser().getId(),
                student.getStudentNumber(),
                student.getUser().getFirstName(),
                student.getUser().getLastName(),
                student.getUser().getEmail(),
                student.getProgram(),
                student.getYearLevel(),
                student.getDepartment(),
                student.getPhone(),
                student.getUser().getStatus().name(),
                student.getVerificationStatus(),
                student.getCreatedAt()
        );
    }
}
