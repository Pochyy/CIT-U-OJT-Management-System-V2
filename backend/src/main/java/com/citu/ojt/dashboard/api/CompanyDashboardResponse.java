package com.citu.ojt.dashboard.api;

public record CompanyDashboardResponse(
        String companyName,
        String verificationStatus,
        int postingsTotal,
        int postingsOpen,
        int postingsDraft,
        int postingsClosed,
        int totalSlots,
        int acceptedSlots,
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
        long unreadNotifications
) {
}
