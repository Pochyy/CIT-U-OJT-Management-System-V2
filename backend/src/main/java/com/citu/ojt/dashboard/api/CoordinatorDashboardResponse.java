package com.citu.ojt.dashboard.api;

import com.citu.ojt.audit.AuditEntry;

import java.util.List;

public record CoordinatorDashboardResponse(
        long students,
        long companies,
        long pendingCompanies,
        long pendingDocuments,
        long openPostings,
        long acceptedPlacements,
        long activePlacements,
        long activeEnrollments,
        long supervisors,
        long certificatesIssued,
        String activeTermName,
        List<AtRiskStudent> atRisk,
        List<AuditEntry> recentActivity
) {

    public record AtRiskStudent(
            Long studentId,
            Long userId,
            String studentName,
            String studentNumber,
            String companyName,
            String positionTitle,
            double completedHours,
            double requiredHours,
            double progressPercent
    ) {
    }
}
