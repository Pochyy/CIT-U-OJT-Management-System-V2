package com.citu.ojt.internship.service;

import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.api.PageResponse;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.internship.api.InternshipRequest;
import com.citu.ojt.internship.api.InternshipResponse;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import com.citu.ojt.internship.repository.InternshipRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class InternshipService {

    private static final BigDecimal DEFAULT_HOURS = BigDecimal.valueOf(486);

    private final InternshipRepository internshipRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final ApplicationRepository applicationRepository;
    private final AuditService auditService;
    private final Clock clock;

    public InternshipService(
            InternshipRepository internshipRepository,
            CompanyProfileRepository companyProfileRepository,
            ApplicationRepository applicationRepository,
            AuditService auditService,
            Clock clock
    ) {
        this.internshipRepository = internshipRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.applicationRepository = applicationRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public InternshipResponse create(Long companyUserId, InternshipRequest request) {
        CompanyProfile company = requireVerifiedCompany(companyUserId);
        validateDates(request);

        Internship internship = new Internship();
        internship.setCompany(company);
        apply(internship, request);
        internship.setStatus(InternshipStatus.DRAFT);
        internship.setAcceptedCount(0);
        internship = internshipRepository.save(internship);

        auditService.record(companyUserId, "INTERNSHIP_CREATE", "INTERNSHIP", internship.getId(),
                null, Map.of("title", internship.getPositionTitle(), "status", internship.getStatus().name()));

        return InternshipResponse.from(internship, 0);
    }

    @Transactional
    public InternshipResponse update(Long companyUserId, Long internshipId, InternshipRequest request) {
        Internship internship = requireOwned(companyUserId, internshipId);
        if (internship.getStatus() == InternshipStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "INTERNSHIP_CLOSED",
                    "A closed posting cannot be edited. Reopen it first.");
        }
        if (request.totalSlots() < internship.getAcceptedCount()) {
            throw new ApiException(HttpStatus.CONFLICT, "SLOTS_BELOW_ACCEPTED",
                    "Total slots cannot be lower than the number of accepted students.");
        }
        validateDates(request);
        apply(internship, request);
        internship = internshipRepository.save(internship);

        auditService.record(companyUserId, "INTERNSHIP_UPDATE", "INTERNSHIP", internship.getId(),
                null, Map.of("title", internship.getPositionTitle()));

        return toResponse(internship);
    }

    @Transactional
    public InternshipResponse changeStatus(Long companyUserId, Long internshipId, InternshipStatus next) {
        Internship internship = requireOwned(companyUserId, internshipId);
        InternshipStatus current = internship.getStatus();

        if (current == next) {
            return toResponse(internship);
        }

        boolean allowed = (current == InternshipStatus.DRAFT && next == InternshipStatus.OPEN)
                || (current == InternshipStatus.OPEN && next == InternshipStatus.CLOSED)
                || (current == InternshipStatus.CLOSED && next == InternshipStatus.OPEN);

        if (!allowed) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_INTERNSHIP_TRANSITION",
                    "Cannot move a posting from " + current + " to " + next + ".");
        }

        if (next == InternshipStatus.OPEN && internship.getDeadline().isBefore(LocalDate.now(clock))) {
            throw new ApiException(HttpStatus.CONFLICT, "DEADLINE_PASSED",
                    "Update the application deadline before reopening this posting.");
        }

        internship.setStatus(next);
        internship = internshipRepository.save(internship);

        auditService.record(companyUserId, "INTERNSHIP_STATUS", "INTERNSHIP", internship.getId(),
                Map.of("status", current.name()), Map.of("status", next.name()));

        return toResponse(internship);
    }

    @Transactional
    public void delete(Long companyUserId, Long internshipId) {
        Internship internship = requireOwned(companyUserId, internshipId);
        if (internship.getStatus() != InternshipStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, "INTERNSHIP_NOT_DRAFT",
                    "Only draft postings can be deleted. Close the posting instead.");
        }
        if (applicationRepository.countByInternship_Id(internshipId) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "INTERNSHIP_HAS_APPLICATIONS",
                    "This posting already has applications and cannot be deleted.");
        }
        internshipRepository.delete(internship);
        auditService.record(companyUserId, "INTERNSHIP_DELETE", "INTERNSHIP", internshipId, null, null);
    }

    @Transactional(readOnly = true)
    public List<InternshipResponse> listForCompany(Long companyUserId) {
        CompanyProfile company = requireCompany(companyUserId);
        return internshipRepository.findByCompany_IdOrderByCreatedAtDesc(company.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<InternshipResponse> searchOpen(String query, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize);
        String q = query == null || query.isBlank() ? null : query.trim().toLowerCase(Locale.ENGLISH);

        Page<Internship> result = internshipRepository.searchOpen(
                InternshipStatus.OPEN, LocalDate.now(clock), q, pageable);

        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public InternshipResponse getOpen(Long internshipId) {
        Internship internship = internshipRepository.findById(internshipId)
                .orElseThrow(() -> notFound());
        if (internship.getStatus() != InternshipStatus.OPEN) {
            throw notFound();
        }
        return toResponse(internship);
    }

    @Transactional(readOnly = true)
    public InternshipResponse getForCompany(Long companyUserId, Long internshipId) {
        return toResponse(requireOwned(companyUserId, internshipId));
    }

    private CompanyProfile requireVerifiedCompany(Long companyUserId) {
        CompanyProfile company = requireCompany(companyUserId);
        if (!"VERIFIED".equals(company.getVerificationStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "COMPANY_NOT_VERIFIED",
                    "Complete company verification before posting an internship.");
        }
        return company;
    }

    private CompanyProfile requireCompany(Long companyUserId) {
        return companyProfileRepository.findByUser_Id(companyUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMPANY_NOT_FOUND",
                        "Company profile was not found."));
    }

    private Internship requireOwned(Long companyUserId, Long internshipId) {
        Internship internship = internshipRepository.findById(internshipId)
                .orElseThrow(this::notFound);
        if (!internship.getCompany().getUser().getId().equals(companyUserId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You do not own this internship posting.");
        }
        return internship;
    }

    private void validateDates(InternshipRequest request) {
        if (request.deadline().isAfter(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATES",
                    "The application deadline must be on or before the start date.");
        }
    }

    private void apply(Internship internship, InternshipRequest request) {
        internship.setPositionTitle(request.positionTitle().trim());
        internship.setDepartment(request.department().trim());
        internship.setDescription(request.description().trim());
        internship.setRequiredSkills(request.requiredSkills().stream()
                .map(String::trim)
                .filter(skill -> !skill.isBlank())
                .distinct()
                .toList());
        internship.setTotalSlots(request.totalSlots());
        internship.setRequiredHours(request.requiredHours() == null ? DEFAULT_HOURS : request.requiredHours());
        internship.setWorkSetup(request.workSetup().trim());
        internship.setStartDate(request.startDate());
        internship.setDeadline(request.deadline());
    }

    private InternshipResponse toResponse(Internship internship) {
        long applications = applicationRepository.countByInternship_Id(internship.getId());
        return InternshipResponse.from(internship, applications);
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "INTERNSHIP_NOT_FOUND", "Internship posting was not found.");
    }
}
