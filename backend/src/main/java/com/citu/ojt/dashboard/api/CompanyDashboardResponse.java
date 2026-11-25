package com.citu.ojt.dashboard.api;

import java.time.LocalDate;

public record CompanyDashboardResponse(
        String companyName,
        String verificationStatus,
        String moaReference,
        LocalDate moaValidFrom,
        LocalDate moaValidUntil,
        String moaStatus,
        long supervisors,
        long activePlacements,
        long completedPlacements,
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
