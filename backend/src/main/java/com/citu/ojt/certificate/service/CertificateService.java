package com.citu.ojt.certificate.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.certificate.api.CertificateResponse;
import com.citu.ojt.certificate.api.CertificateVerificationResponse;
import com.citu.ojt.certificate.api.EligibleInternResponse;
import com.citu.ojt.certificate.domain.Certificate;
import com.citu.ojt.certificate.repository.CertificateRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.completion.service.CompletionService;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.placement.domain.Placement;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.storage.StorageService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CertificateService {

    private static final double DEFAULT_REQUIRED_HOURS = 486.0;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMMM d, yyyy");

    private final CertificateRepository certificateRepository;
    private final ApplicationRepository applicationRepository;
    private final AttendanceRepository attendanceRepository;
    private final PlacementRepository placementRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final CertificatePdfService pdfService;
    private final CompletionService completionService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock clock;
    private final String frontendUrl;

    public CertificateService(
            CertificateRepository certificateRepository,
            ApplicationRepository applicationRepository,
            AttendanceRepository attendanceRepository,
            PlacementRepository placementRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            UserRepository userRepository,
            StorageService storageService,
            CertificatePdfService pdfService,
            CompletionService completionService,
            NotificationService notificationService,
            AuditService auditService,
            Clock clock,
            @Value("${app.frontend-url:http://localhost:5174}") String frontendUrl
    ) {
        this.certificateRepository = certificateRepository;
        this.applicationRepository = applicationRepository;
        this.attendanceRepository = attendanceRepository;
        this.placementRepository = placementRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.pdfService = pdfService;
        this.completionService = completionService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.clock = clock;
        this.frontendUrl = frontendUrl.endsWith("/")
                ? frontendUrl.substring(0, frontendUrl.length() - 1)
                : frontendUrl;
    }

    @Transactional(readOnly = true)
    public List<EligibleInternResponse> eligibleForCompany(Long companyUserId) {
        CompanyProfile company = requireCompany(companyUserId);
        return applicationRepository
                .findByInternship_Company_IdAndStatusOrderByAppliedAtDesc(
                        company.getId(), ApplicationStatus.ACCEPTED)
                .stream()
                .map(this::eligible)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EligibleInternResponse> eligibleForCoordinator() {
        return applicationRepository.findByStatusOrderByDecidedAtDesc(ApplicationStatus.ACCEPTED)
                .stream()
                .map(this::eligible)
                .toList();
    }

    @Transactional
    public CertificateResponse issue(Long companyUserId, Long applicationId) {
        CompanyProfile company = requireCompany(companyUserId);
        Application application = requireApplication(applicationId);
        if (!application.getInternship().getCompany().getId().equals(company.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You do not have access to this application.");
        }
        return issueInternal(application, company.getUser(), companyUserId, null);
    }

    @Transactional
    public CertificateResponse issueForCoordinator(Long coordinatorUserId, Long applicationId) {
        return issueInternal(requireApplication(applicationId),
                userRepository.getReferenceById(coordinatorUserId), coordinatorUserId, null);
    }

    @Transactional
    public List<CertificateResponse> bulkIssueForCoordinator(Long coordinatorUserId) {
        User coordinator = userRepository.getReferenceById(coordinatorUserId);
        List<CertificateResponse> issued = new ArrayList<>();
        for (Application application : applicationRepository
                .findByStatusOrderByDecidedAtDesc(ApplicationStatus.ACCEPTED)) {
            if (certificateRepository.findByApplication_IdAndRevokedAtIsNull(application.getId()).isPresent()) {
                continue;
            }
            if (!completionService.isSignedOff(application.getId())) {
                continue;
            }
            issued.add(issueInternal(application, coordinator, coordinatorUserId, null));
        }
        return issued;
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> listForCompany(Long companyUserId) {
        CompanyProfile company = requireCompany(companyUserId);
        return certificateRepository
                .findByApplication_Internship_Company_IdOrderByIssuedAtDesc(company.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> listForStudent(Long studentUserId) {
        StudentProfile student = requireStudent(studentUserId);
        return certificateRepository.findByApplication_Student_IdOrderByIssuedAtDesc(student.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> listAll() {
        return certificateRepository.findAllByOrderByIssuedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CertificateResponse revoke(Long certificateId, String reason, Long actorId) {
        if (reason == null || reason.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "REVOCATION_REASON_REQUIRED",
                    "A revocation reason is required.");
        }
        Certificate certificate = certificateRepository.findById(certificateId)
                .orElseThrow(this::notFound);
        if (certificate.getRevokedAt() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "CERTIFICATE_ALREADY_REVOKED",
                    "This certificate has already been revoked.");
        }

        certificate.setRevokedAt(LocalDateTime.now(clock));
        certificate.setRevokedBy(userRepository.getReferenceById(actorId));
        certificate.setRevocationReason(reason.trim());
        certificate = certificateRepository.save(certificate);

        notificationService.create(
                certificate.getApplication().getStudent().getUser().getId(),
                "CERTIFICATE_REVOKED",
                "Certificate revoked",
                "Your certificate " + certificate.getSerial() + " was revoked: " + certificate.getRevocationReason(),
                "CERTIFICATE",
                certificate.getId()
        );
        auditService.record(actorId, "CERTIFICATE_REVOKE", "CERTIFICATE", certificate.getId(),
                null, Map.of("reason", certificate.getRevocationReason()));
        return toResponse(certificate);
    }

    @Transactional
    public CertificateResponse reissue(Long certificateId, String reason, Long actorId) {
        Certificate old = certificateRepository.findById(certificateId)
                .orElseThrow(this::notFound);

        if (old.getRevokedAt() == null) {
            revoke(certificateId, reason == null || reason.isBlank() ? "Reissued" : reason, actorId);
        }
        return issueInternal(old.getApplication(),
                userRepository.getReferenceById(actorId), actorId, old);
    }

    @Transactional(readOnly = true)
    public CertificateDownload download(Long certificateId, AuthPrincipal principal) {
        Certificate certificate = certificateRepository.findById(certificateId)
                .orElseThrow(this::notFound);
        authorize(certificate, principal);

        if (certificate.getRevokedAt() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "CERTIFICATE_REVOKED",
                    "This certificate has been revoked.");
        }
        if (certificate.getPdfKey() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "CERTIFICATE_FILE_NOT_FOUND",
                    "Certificate file was not found.");
        }

        return new CertificateDownload(
                storageService.open(certificate.getPdfKey()),
                certificate.getSerial() + ".pdf",
                "application/pdf",
                -1
        );
    }

    @Transactional(readOnly = true)
    public CertificateVerificationResponse verify(String code) {
        Certificate certificate = certificateRepository.findByVerificationCodeIgnoreCase(code)
                .orElseThrow(this::notFound);
        Application application = certificate.getApplication();
        boolean revoked = certificate.getRevokedAt() != null;
        return new CertificateVerificationResponse(
                certificate.getSerial(),
                displayName(application.getStudent()),
                application.getStudent().getStudentNumber(),
                application.getInternship().getCompany().getCompanyName(),
                application.getInternship().getPositionTitle(),
                completedHours(application.getId()),
                certificate.getIssuedAt(),
                !revoked,
                revoked,
                certificate.getRevocationReason()
        );
    }

    private CertificateResponse issueInternal(
            Application application,
            User issuer,
            Long actorId,
            Certificate replaces
    ) {
        if (application.getStatus() != ApplicationStatus.ACCEPTED) {
            throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_NOT_ACCEPTED",
                    "Only accepted interns can receive a certificate.");
        }
        if (certificateRepository.findByApplication_IdAndRevokedAtIsNull(application.getId()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "CERTIFICATE_EXISTS",
                    "An active certificate already exists for this application.");
        }
        if (!completionService.isSignedOff(application.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "COMPLETION_INCOMPLETE",
                    "The completion checklist must be signed off before a certificate is issued.");
        }

        if (replaces == null) {
            replaces = certificateRepository
                    .findFirstByApplication_IdOrderByIssuedAtDesc(application.getId())
                    .orElse(null);
        }

        double completed = completedHours(application.getId());
        double required = requiredHours(application);
        if (completed < required) {
            throw new ApiException(HttpStatus.CONFLICT, "HOURS_INCOMPLETE",
                    "The intern has not completed the required OJT hours yet.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        CertificateCodes codes = generateCodes(now.getYear());
        String verificationUrl = frontendUrl + "/verify-certificate?code=" + codes.verificationCode();

        byte[] pdf = pdfService.generate(
                displayName(application.getStudent()),
                application.getStudent().getStudentNumber(),
                application.getInternship().getCompany().getCompanyName(),
                application.getInternship().getPositionTitle(),
                completed,
                displayName(issuer),
                now.format(DATE_FMT),
                codes.serial(),
                codes.verificationCode(),
                verificationUrl
        );

        StorageService.StoredObject stored = storageService.store(
                pdf,
                "certificate-" + codes.serial() + ".pdf",
                "application/pdf"
        );

        Certificate certificate = new Certificate();
        certificate.setApplication(application);
        certificate.setSerial(codes.serial());
        certificate.setVerificationCode(codes.verificationCode());
        certificate.setIssuedBy(issuer);
        certificate.setIssuedAt(now);
        certificate.setPdfKey(stored.key());
        certificate.setReplacesCertificate(replaces);

        try {
            certificate = certificateRepository.save(certificate);
        } catch (RuntimeException ex) {
            storageService.delete(stored.key());
            throw ex;
        }

        notificationService.create(
                application.getStudent().getUser().getId(),
                "CERTIFICATE_ISSUED",
                "Certificate issued",
                "Your OJT completion certificate for " + application.getInternship().getPositionTitle()
                        + " is ready to download.",
                "CERTIFICATE",
                certificate.getId()
        );
        auditService.record(actorId, "CERTIFICATE_ISSUE", "CERTIFICATE", certificate.getId(),
                null, Map.of("applicationId", application.getId(), "serial", certificate.getSerial()));
        return toResponse(certificate, completed, required);
    }

    private EligibleInternResponse eligible(Application application) {
        double completed = completedHours(application.getId());
        double required = requiredHours(application);
        Certificate certificate = certificateRepository
                .findByApplication_IdAndRevokedAtIsNull(application.getId())
                .orElse(null);
        boolean signedOff = completionService.isSignedOff(application.getId());
        return new EligibleInternResponse(
                application.getId(),
                displayName(application.getStudent()),
                application.getStudent().getStudentNumber(),
                completed,
                required,
                required <= 0 ? 0 : Math.min(100, round1(completed / required * 100)),
                completed >= required && signedOff,
                certificate != null,
                signedOff,
                certificate == null ? null : certificate.getId()
        );
    }

    private CertificateResponse toResponse(Certificate certificate) {
        Application application = certificate.getApplication();
        return toResponse(certificate, completedHours(application.getId()), requiredHours(application));
    }

    private CertificateResponse toResponse(Certificate certificate, double completed, double required) {
        Application application = certificate.getApplication();
        return new CertificateResponse(
                certificate.getId(),
                application.getId(),
                displayName(application.getStudent()),
                application.getStudent().getStudentNumber(),
                application.getInternship().getCompany().getCompanyName(),
                application.getInternship().getPositionTitle(),
                completed,
                required,
                certificate.getSerial(),
                certificate.getVerificationCode(),
                certificate.getIssuedAt(),
                "/api/v1/certificates/" + certificate.getId() + "/download",
                certificate.getRevokedAt() != null,
                certificate.getRevocationReason(),
                certificate.getReplacesCertificate() == null
                        ? null
                        : certificate.getReplacesCertificate().getId()
        );
    }

    private void authorize(Certificate certificate, AuthPrincipal principal) {
        if (principal == null) {
            throw forbidden();
        }
        if (principal.role() == Role.COORDINATOR || principal.role() == Role.ADMIN) {
            return;
        }

        Application application = certificate.getApplication();
        if (principal.role() == Role.STUDENT
                && application.getStudent().getUser().getId().equals(principal.userId())) {
            return;
        }
        if (principal.role() == Role.COMPANY
                && application.getInternship().getCompany().getUser().getId().equals(principal.userId())) {
            return;
        }
        throw forbidden();
    }

    private CertificateCodes generateCodes(int year) {
        for (int attempt = 0; attempt < 5; attempt++) {
            String random = UUID.randomUUID().toString().replace("-", "").toUpperCase();
            String serial = "CITU-OJT-" + year + "-" + random.substring(0, 8);
            String verificationCode = random.substring(8, 18);
            if (!certificateRepository.existsBySerial(serial)
                    && !certificateRepository.existsByVerificationCode(verificationCode)) {
                return new CertificateCodes(serial, verificationCode);
            }
        }
        throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "CODE_GENERATION_FAILED",
                "Unable to generate a unique certificate code.");
    }

    private double completedHours(Long applicationId) {
        List<AttendanceSession> sessions = attendanceRepository
                .findByApplication_IdOrderByWorkDateAsc(applicationId);
        int minutes = sessions.stream()
                .map(AttendanceSession::getMinutesWorked)
                .filter(value -> value != null)
                .mapToInt(Integer::intValue)
                .sum();
        return round1(minutes / 60.0);
    }

    private double requiredHours(Application application) {
        Placement placement = placementRepository.findByApplication_Id(application.getId()).orElse(null);
        if (placement != null && placement.getEnrollment() != null) {
            return placement.getEnrollment().getRequiredHours().doubleValue();
        }
        return application.getInternship().getRequiredHours() == null
                ? DEFAULT_REQUIRED_HOURS
                : application.getInternship().getRequiredHours().doubleValue();
    }

    private Application requireApplication(Long applicationId) {
        return applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND",
                        "Application was not found."));
    }

    private CompanyProfile requireCompany(Long userId) {
        return companyProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMPANY_NOT_FOUND",
                        "Company profile was not found."));
    }

    private StudentProfile requireStudent(Long userId) {
        return studentProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND",
                        "Student profile was not found."));
    }

    private String displayName(StudentProfile student) {
        return displayName(student.getUser(), student.getStudentNumber());
    }

    private String displayName(User user) {
        return displayName(user, user.getEmail());
    }

    private String displayName(User user, String fallback) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isBlank() ? (fallback == null ? "CIT-U OJT" : fallback) : name;
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "CERTIFICATE_NOT_FOUND", "Certificate was not found.");
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "You do not have access to this certificate.");
    }

    private record CertificateCodes(String serial, String verificationCode) {
    }
}
