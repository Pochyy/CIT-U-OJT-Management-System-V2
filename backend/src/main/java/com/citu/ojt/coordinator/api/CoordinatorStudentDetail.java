package com.citu.ojt.coordinator.api;

import com.citu.ojt.attendance.api.StudentAttendanceSummary;
import com.citu.ojt.document.api.DocumentView;
import com.citu.ojt.enrollment.api.EnrollmentResponse;
import com.citu.ojt.placement.api.PlacementResponse;

import java.util.List;

public record CoordinatorStudentDetail(
        CoordinatorStudentRow student,
        StudentAttendanceSummary progress,
        EnrollmentResponse enrollment,
        PlacementResponse placement,
        List<CoordinatorApplicationSummary> applications,
        List<DocumentView> documents,
        List<CoordinatorCertificateSummary> certificates
) {
}
