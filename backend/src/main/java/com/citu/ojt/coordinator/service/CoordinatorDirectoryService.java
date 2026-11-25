package com.citu.ojt.coordinator.service;

import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.service.AttendanceService;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import com.citu.ojt.certificate.repository.CertificateRepository;
import com.citu.ojt.common.api.PageResponse;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.coordinator.api.CoordinatorApplicationSummary;
import com.citu.ojt.coordinator.api.CoordinatorCertificateSummary;
import com.citu.ojt.coordinator.api.CoordinatorCompanyDetail;
import com.citu.ojt.coordinator.api.CoordinatorCompanyRow;
import com.citu.ojt.coordinator.api.CoordinatorMoaRequest;
import com.citu.ojt.coordinator.api.CoordinatorStatusRequest;
import com.citu.ojt.coordinator.api.CoordinatorStudentDetail;
import com.citu.ojt.coordinator.api.CoordinatorStudentRow;
import com.citu.ojt.coordinator.api.CoordinatorVerificationRequest;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.enrollment.api.EnrollmentResponse;
import com.citu.ojt.enrollment.service.EnrollmentService;
import com.citu.ojt.internship.api.InternshipResponse;
import com.citu.ojt.internship.repository.InternshipRepository;
import com.citu.ojt.placement.api.PlacementResponse;
import com.citu.ojt.placement.service.PlacementService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.supervisor.api.CompanySupervisorResponse;
import com.citu.ojt.supervisor.repository.CompanySupervisorRepository;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CoordinatorDirectoryService {

    private static final Set<UserStatus> ALLOWED_ACCOUNT_STATUSES =
            EnumSet.of(UserStatus.ACTIVE, UserStatus.SUSPENDED, UserStatus.INACTIVE);
    private static final Set<String> ALLOWED_VERIFICATION_STATUSES =
            Set.of("PENDING", "VERIFIED", "REJECTED");

    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final InternshipRepository internshipRepository;
    private final CertificateRepository certificateRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final DocumentService documentService;
    private final AttendanceService attendanceService;
    private final EnrollmentService enrollmentService;
    private final PlacementService placementService;
    private final CompanySupervisorRepository supervisorRepository;
    private final AuditService auditService;
    private final Clock clock;

    public CoordinatorDirectoryService(
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            UserRepository userRepository,
            ApplicationRepository applicationRepository,
            InternshipRepository internshipRepository,
            CertificateRepository certificateRepository,
            RefreshTokenRepository refreshTokenRepository,
            DocumentService documentService,
            AttendanceService attendanceService,
            EnrollmentService enrollmentService,
            PlacementService placementService,
            CompanySupervisorRepository supervisorRepository,
            AuditService auditService,
            Clock clock
    ) {
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.internshipRepository = internshipRepository;
        this.certificateRepository = certificateRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.documentService = documentService;
        this.attendanceService = attendanceService;
        this.enrollmentService = enrollmentService;
        this.placementService = placementService;
        this.supervisorRepository = supervisorRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<CoordinatorStudentRow> listStudents(
            String q,
            UserStatus status,
            String verification,
            int page,
            int size
    ) {
        Page<StudentProfile> result = studentProfileRepository.search(
                normalize(q),
                status,
                normalizeStatus(verification),
                PageRequest.of(Math.max(0, page), clampSize(size))
        );
        return PageResponse.from(result.map(CoordinatorStudentRow::from));
    }

    @Transactional(readOnly = true)
    public CoordinatorStudentDetail getStudent(Long studentId) {
        StudentProfile student = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> notFound("STUDENT_NOT_FOUND", "Student profile not found."));

        return new CoordinatorStudentDetail(
                CoordinatorStudentRow.from(student),
                attendanceService.progressForStudent(studentId),
                enrollmentService.currentForStudent(studentId),
                placementService.currentForStudent(studentId),
                applicationRepository.findByStudent_IdOrderByAppliedAtDesc(studentId)
                        .stream()
                        .map(CoordinatorApplicationSummary::from)
                        .toList(),
                documentService.listForOwner(DocumentOwnerType.STUDENT, studentId),
                certificateRepository.findByApplication_Student_IdOrderByIssuedAtDesc(studentId)
                        .stream()
                        .map(CoordinatorCertificateSummary::from)
                        .toList()
        );
    }

    @Transactional
    public CoordinatorStudentRow updateStudentStatus(
            Long studentId,
            CoordinatorStatusRequest request,
            Long actorId
    ) {
        StudentProfile student = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> notFound("STUDENT_NOT_FOUND", "Student profile not found."));
        User user = student.getUser();
        UserStatus status = requireStatus(request.status());
        String before = user.getStatus().name();

        user.setStatus(status);
        user = saveUser(user, actorId, "STUDENT_STATUS", "STUDENT", studentId, before, status, request.reason());
        if (status != UserStatus.ACTIVE) {
            refreshTokenRepository.revokeAllForUser(user.getId(), LocalDateTime.now(clock));
        }

        return CoordinatorStudentRow.from(student);
    }

    @Transactional(readOnly = true)
    public PageResponse<CoordinatorCompanyRow> listCompanies(
            String q,
            UserStatus status,
            String verification,
            int page,
            int size
    ) {
        Page<CompanyProfile> result = companyProfileRepository.search(
                normalize(q),
                status,
                normalizeStatus(verification),
                PageRequest.of(Math.max(0, page), clampSize(size))
        );
        return PageResponse.from(result.map(CoordinatorCompanyRow::from));
    }

    @Transactional(readOnly = true)
    public CoordinatorCompanyDetail getCompany(Long companyId) {
        CompanyProfile company = companyProfileRepository.findById(companyId)
                .orElseThrow(() -> notFound("COMPANY_NOT_FOUND", "Company profile not found."));

        return new CoordinatorCompanyDetail(
                CoordinatorCompanyRow.from(company),
                internshipRepository.findByCompany_IdOrderByCreatedAtDesc(companyId)
                        .stream()
                        .map(internship -> InternshipResponse.from(
                                internship, applicationRepository.countByInternship_Id(internship.getId())))
                        .toList(),
                applicationRepository.findByInternship_Company_IdOrderByAppliedAtDesc(companyId)
                        .stream()
                        .map(CoordinatorApplicationSummary::from)
                        .toList(),
                documentService.listForOwner(DocumentOwnerType.COMPANY, companyId),
                certificateRepository.findByIssuedBy_IdOrderByIssuedAtDesc(company.getUser().getId())
                        .stream()
                        .map(CoordinatorCertificateSummary::from)
                        .toList(),
                supervisorRepository.findByCompany_IdOrderByLastNameAscFirstNameAsc(companyId)
                        .stream()
                        .map(CompanySupervisorResponse::from)
                        .toList()
        );
    }

    @Transactional
    public CoordinatorCompanyRow updateCompanyStatus(
            Long companyId,
            CoordinatorStatusRequest request,
            Long actorId
    ) {
        CompanyProfile company = companyProfileRepository.findById(companyId)
                .orElseThrow(() -> notFound("COMPANY_NOT_FOUND", "Company profile not found."));
        User user = company.getUser();
        UserStatus status = requireStatus(request.status());
        String before = user.getStatus().name();

        user.setStatus(status);
        user = saveUser(user, actorId, "COMPANY_STATUS", "COMPANY", companyId, before, status, request.reason());
        if (status != UserStatus.ACTIVE) {
            refreshTokenRepository.revokeAllForUser(user.getId(), LocalDateTime.now(clock));
        }

        return CoordinatorCompanyRow.from(company);
    }

    @Transactional
    public CoordinatorCompanyRow updateCompanyVerification(
            Long companyId,
            CoordinatorVerificationRequest request,
            Long actorId
    ) {
        CompanyProfile company = companyProfileRepository.findById(companyId)
                .orElseThrow(() -> notFound("COMPANY_NOT_FOUND", "Company profile not found."));

        String status = request.status().trim().toUpperCase(Locale.ENGLISH);
        if (!ALLOWED_VERIFICATION_STATUSES.contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_STATUS",
                    "Verification status must be PENDING, VERIFIED, or REJECTED.");
        }

        String before = company.getVerificationStatus();
        company.setVerificationStatus(status);
        company.setVerifiedAt("VERIFIED".equals(status) ? LocalDateTime.now(clock) : null);
        companyProfileRepository.save(company);

        Map<String, Object> beforeValues = new LinkedHashMap<>();
        beforeValues.put("verificationStatus", before);
        Map<String, Object> afterValues = new LinkedHashMap<>();
        afterValues.put("verificationStatus", status);
        if (request.reason() != null && !request.reason().isBlank()) {
            afterValues.put("reason", request.reason().trim());
        }
        auditService.record(actorId, "COMPANY_VERIFICATION", "COMPANY", companyId,
                beforeValues, afterValues);

        return CoordinatorCompanyRow.from(company);
    }

    @Transactional
    public CoordinatorCompanyRow updateCompanyMoa(
            Long companyId,
            CoordinatorMoaRequest request,
            Long actorId
    ) {
        CompanyProfile company = companyProfileRepository.findById(companyId)
                .orElseThrow(() -> notFound("COMPANY_NOT_FOUND", "Company profile not found."));

        if (request.validFrom() != null && request.validUntil() != null
                && request.validUntil().isBefore(request.validFrom())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MOA_DATES",
                    "The MOA end date must be on or after the start date.");
        }

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("reference", company.getMoaReference());
        before.put("validFrom", company.getMoaValidFrom());
        before.put("validUntil", company.getMoaValidUntil());
        before.values().removeIf(value -> value == null);

        company.setMoaReference(request.reference() == null || request.reference().isBlank()
                ? null
                : request.reference().trim());
        company.setMoaValidFrom(request.validFrom());
        company.setMoaValidUntil(request.validUntil());
        companyProfileRepository.save(company);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("reference", company.getMoaReference());
        after.put("validFrom", company.getMoaValidFrom());
        after.put("validUntil", company.getMoaValidUntil());
        after.values().removeIf(value -> value == null);
        auditService.record(actorId, "COMPANY_MOA_UPDATE", "COMPANY", companyId, before, after);

        return CoordinatorCompanyRow.from(company);
    }

    private User saveUser(
            User user,
            Long actorId,
            String action,
            String entityType,
            Long entityId,
            String before,
            UserStatus status,
            String reason
    ) {
        user.setStatus(status);
        user = userRepository.save(user);
        Map<String, Object> beforeValues = new LinkedHashMap<>();
        beforeValues.put("accountStatus", before);
        Map<String, Object> afterValues = new LinkedHashMap<>();
        afterValues.put("accountStatus", status.name());
        if (reason != null && !reason.isBlank()) {
            afterValues.put("reason", reason.trim());
        }
        auditService.record(actorId, action, entityType, entityId, beforeValues, afterValues);
        return user;
    }

    private UserStatus requireStatus(UserStatus status) {
        if (status == null || !ALLOWED_ACCOUNT_STATUSES.contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ACCOUNT_STATUS",
                    "Account status must be ACTIVE, SUSPENDED, or INACTIVE.");
        }
        return status;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String normalizeStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ENGLISH);
        return ALLOWED_VERIFICATION_STATUSES.contains(normalized) ? normalized : value.trim();
    }

    private int clampSize(int size) {
        return Math.max(1, Math.min(100, size));
    }

    private ApiException notFound(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message);
    }
}
