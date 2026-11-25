package com.citu.ojt.coordinator.api;

import com.citu.ojt.attendance.api.StudentAttendanceSummary;
import com.citu.ojt.document.api.DocumentView;

import java.util.List;

public record CoordinatorStudentDetail(
        CoordinatorStudentRow student,
        StudentAttendanceSummary progress,
        List<CoordinatorApplicationSummary> applications,
        List<DocumentView> documents,
        List<CoordinatorCertificateSummary> certificates
) {
}
