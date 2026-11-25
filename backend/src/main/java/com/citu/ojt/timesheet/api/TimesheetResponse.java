package com.citu.ojt.timesheet.api;

import com.citu.ojt.timesheet.domain.Timesheet;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TimesheetResponse(
        Long id,
        Long applicationId,
        Long studentId,
        String studentName,
        String studentNumber,
        String companyName,
        String positionTitle,
        LocalDate weekStart,
        LocalDate weekEnd,
        String status,
        LocalDateTime submittedAt,
        LocalDateTime reviewedAt,
        String reviewNotes,
        int totalMinutes
) {

    public static TimesheetResponse from(Timesheet timesheet) {
        StudentProfile student = timesheet.getApplication().getStudent();
        User user = student.getUser();
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();

        return new TimesheetResponse(
                timesheet.getId(),
                timesheet.getApplication().getId(),
                student.getId(),
                name.isBlank() ? student.getStudentNumber() : name,
                student.getStudentNumber(),
                timesheet.getApplication().getInternship().getCompany().getCompanyName(),
                timesheet.getApplication().getInternship().getPositionTitle(),
                timesheet.getWeekStart(),
                timesheet.getWeekEnd(),
                timesheet.getStatus().name(),
                timesheet.getSubmittedAt(),
                timesheet.getReviewedAt(),
                timesheet.getReviewNotes(),
                timesheet.getTotalMinutes()
        );
    }
}
