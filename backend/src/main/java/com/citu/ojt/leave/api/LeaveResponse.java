package com.citu.ojt.leave.api;

import com.citu.ojt.leave.domain.LeaveRequest;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record LeaveResponse(
        Long id,
        Long applicationId,
        Long studentId,
        String studentName,
        String studentNumber,
        String companyName,
        String positionTitle,
        LocalDate startDate,
        LocalDate endDate,
        String leaveType,
        String reason,
        String status,
        String reviewNotes,
        LocalDateTime reviewedAt,
        LocalDateTime createdAt
) {

    public static LeaveResponse from(LeaveRequest leave) {
        StudentProfile student = leave.getApplication().getStudent();
        User user = student.getUser();
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();

        return new LeaveResponse(
                leave.getId(),
                leave.getApplication().getId(),
                student.getId(),
                name.isBlank() ? student.getStudentNumber() : name,
                student.getStudentNumber(),
                leave.getApplication().getInternship().getCompany().getCompanyName(),
                leave.getApplication().getInternship().getPositionTitle(),
                leave.getStartDate(),
                leave.getEndDate(),
                leave.getLeaveType().name(),
                leave.getReason(),
                leave.getStatus().name(),
                leave.getReviewNotes(),
                leave.getReviewedAt(),
                leave.getCreatedAt()
        );
    }
}
