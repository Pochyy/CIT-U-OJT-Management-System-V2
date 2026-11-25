package com.citu.ojt.dashboard.api;

import com.citu.ojt.attendance.api.StudentAttendanceSummary;

public record StudentDashboardResponse(
        String studentName,
        String studentNumber,
        String program,
        Integer yearLevel,
        String verificationStatus,
        StudentAttendanceSummary progress,
        int applicationsTotal,
        int applicationsSubmitted,
        int applicationsShortlisted,
        int applicationsAccepted,
        int applicationsRejected,
        int applicationsWithdrawn,
        int documentsRequired,
        int documentsUploaded,
        int documentsVerified,
        int documentsPending,
        int certificatesIssued,
        long unreadNotifications,
        long openPostings
) {
}
