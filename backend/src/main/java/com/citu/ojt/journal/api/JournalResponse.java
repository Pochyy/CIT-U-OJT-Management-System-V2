package com.citu.ojt.journal.api;

import com.citu.ojt.journal.domain.WeeklyJournal;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record JournalResponse(
        Long id,
        Long applicationId,
        Long studentId,
        String studentName,
        String studentNumber,
        String companyName,
        String positionTitle,
        LocalDate weekStart,
        LocalDate weekEnd,
        String summary,
        String status,
        LocalDateTime submittedAt,
        LocalDateTime reviewedAt,
        String reviewNotes
) {

    public static JournalResponse from(WeeklyJournal journal) {
        StudentProfile student = journal.getApplication().getStudent();
        User user = student.getUser();
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();

        return new JournalResponse(
                journal.getId(),
                journal.getApplication().getId(),
                student.getId(),
                name.isBlank() ? student.getStudentNumber() : name,
                student.getStudentNumber(),
                journal.getApplication().getInternship().getCompany().getCompanyName(),
                journal.getApplication().getInternship().getPositionTitle(),
                journal.getWeekStart(),
                journal.getWeekEnd(),
                journal.getSummary(),
                journal.getStatus().name(),
                journal.getSubmittedAt(),
                journal.getReviewedAt(),
                journal.getReviewNotes()
        );
    }
}
