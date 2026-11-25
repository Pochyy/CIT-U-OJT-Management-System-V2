package com.citu.ojt.placement.api;

import com.citu.ojt.attendance.api.StudentAttendanceSummary;
import com.citu.ojt.enrollment.domain.OjtEnrollment;
import com.citu.ojt.placement.domain.Placement;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PlacementResponse(
        Long id,
        Long applicationId,
        Long studentId,
        String studentName,
        String studentNumber,
        String positionTitle,
        String companyName,
        Long termId,
        String termName,
        Long supervisorId,
        String supervisorName,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        String moaReference,
        LocalDate moaValidFrom,
        LocalDate moaValidUntil,
        String moaStatus,
        BigDecimal requiredHours,
        double completedHours,
        double progressPercent
) {

    public static PlacementResponse from(Placement placement, StudentAttendanceSummary progress) {
        StudentProfile student = placement.getApplication().getStudent();
        User user = student.getUser();
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        OjtEnrollment enrollment = placement.getEnrollment();
        BigDecimal required = enrollment != null
                ? enrollment.getRequiredHours()
                : placement.getApplication().getInternship().getRequiredHours();
        if (required == null) {
            required = BigDecimal.valueOf(486);
        }

        double completed = progress == null ? 0 : progress.completedHours();
        double percent = required.doubleValue() <= 0
                ? 0
                : Math.min(100, Math.round(completed / required.doubleValue() * 1000.0) / 10.0);
        var company = placement.getApplication().getInternship().getCompany();
        LocalDate today = LocalDate.now();
        String moaStatus;
        if (company.getMoaValidUntil() == null) {
            moaStatus = "NOT_SET";
        } else if (company.getMoaValidUntil().isBefore(today)) {
            moaStatus = "EXPIRED";
        } else if (company.getMoaValidFrom() != null && company.getMoaValidFrom().isAfter(today)) {
            moaStatus = "NOT_STARTED";
        } else {
            moaStatus = "VALID";
        }

        return new PlacementResponse(
                placement.getId(),
                placement.getApplication().getId(),
                student.getId(),
                name.isBlank() ? student.getStudentNumber() : name,
                student.getStudentNumber(),
                placement.getApplication().getInternship().getPositionTitle(),
                placement.getApplication().getInternship().getCompany().getCompanyName(),
                enrollment == null ? null : enrollment.getTerm().getId(),
                enrollment == null ? null : enrollment.getTerm().getName(),
                placement.getSupervisor() == null ? null : placement.getSupervisor().getId(),
                placement.getSupervisor() == null
                        ? null
                        : (placement.getSupervisor().getFirstName() + " "
                                + placement.getSupervisor().getLastName()).trim(),
                placement.getStartDate(),
                placement.getEndDate(),
                placement.getStatus().name(),
                company.getMoaReference(),
                company.getMoaValidFrom(),
                company.getMoaValidUntil(),
                moaStatus,
                required,
                completed,
                percent
        );
    }
}
