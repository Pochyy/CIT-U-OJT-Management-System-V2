package com.citu.ojt.coordinator.api;

import com.citu.ojt.document.api.DocumentView;
import com.citu.ojt.internship.api.InternshipResponse;
import com.citu.ojt.supervisor.api.CompanySupervisorResponse;

import java.util.List;

public record CoordinatorCompanyDetail(
        CoordinatorCompanyRow company,
        List<InternshipResponse> postings,
        List<CoordinatorApplicationSummary> applications,
        List<DocumentView> documents,
        List<CoordinatorCertificateSummary> certificates,
        List<CompanySupervisorResponse> supervisors
) {
}
