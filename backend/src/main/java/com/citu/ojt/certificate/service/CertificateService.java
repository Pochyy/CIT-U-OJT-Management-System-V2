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
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.storage.StorageService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final StorageService storageService;
    private final CertificatePdfService pdfService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock clock;

    public CertificateService(
            CertificateRepository certificateRepository,
            ApplicationRepository applicationRepository,
            AttendanceRepository attendanceRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            StorageService storageService,
            CertificatePdfService pdfService,
            NotificationService notificationService,
            AuditService auditService,
            Clock clock
    ) {
        this.certificateRepository = certificateRepository;
        this.applicationRepository = applicationRepository;
        this.attendanceRepository = attendanceRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.storageService = storageService;
        this.pdfService = pdfService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<EligibleInternResponse> eligibleForCompany(Long companyUserId) {
        CompanyProfile company = requireCompany(companyUserId);
        return applicationRepository
                .findByInternship_Company_IdAndStatusOrderByAppliedAtDesc(
                        company.getId(), ApplicationStatus.ACCEPTED)
                .stream()
                .map(application -> {
                    double completed = completedHours(application.getId());
                    double required = requiredHours(application);
                    Certificate certificate = certificateRepository
                            .findByApplication_Id(application.getId())
                            .orElse(null);
                    return new EligibleInternResponse(
                            application.getId(),
                            displayName(application.getStudent()),
                            application.getStudent().getStudentNumber(),
                            completed,
                            required,
                            required <= 0 ? 0 : Math.min(100, round1(completed / required * 100)),
                            completed >= required,
                            certificate != null,
                            certificate == null ? null : certificate.getId()
                    );
                })
                .toList();
    }

    @Transactional
    public CertificateResponse issue(Long companyUserId, Long applicationId) {
        CompanyProfile company = requireCompany(companyUserId);
        Application application = applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND",
                        "Application was not found."));

        if (!application.getInternship().getCompany().getId().equals(company.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You do not have access to this application.");
        }
        if (application.getStatus() != ApplicationStatus.ACCEPTED) {
            throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_NOT_ACCEPTED",
                    "Only accepted interns can receive a certificate.");
        }
        if (certificateRepository.findByApplication_Id(applicationId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "CERTIFICATE_EXISTS",
                    "A certificate has already been issued for this application.");
        }

        double completed = completedHours(application.getId());
        double required = requiredHours(application);
        if (completed < required) {
            throw new ApiException(HttpStatus.CONFLICT, "HOURS_INCOMPLETE",
                    "The intern has not completed the required OJT hours yet.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        CertificateCodes codes = generateCodes(now.getYear());
        String issuedByName = displayName(company.getUser());
        String studentName = displayName(application.getStudent());

        byte[] pdf = pdfService.generate(
                studentName,
                application.getStudent().getStudentNumber(),
                company.getCompanyName(),
                application.getInternship().getPositionTitle(),
                completed,
                issuedByName,
                now.format(DATE_FMT),
                codes.serial(),
                codes.verificationCode()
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
        certificate.setIssuedBy(company.getUser());
        certificate.setIssuedAt(now);
        certificate.setPdfKey(stored.key());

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

        auditService.record(companyUserId, "CERTIFICATE_ISSUE", "CERTIFICATE", certificate.getId(),
                null, Map.of("applicationId", applicationId, "serial", certificate.getSerial()));

        return toResponse(certificate, completed, required);
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> listForCompany(Long companyUserId) {
        return certificateRepository.findByIssuedBy_IdOrderByIssuedAtDesc(companyUserId).stream()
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
    public CertificateDownload download(Long certificateId, AuthPrincipal principal) {
        Certificate certificate = certificateRepository.findById(certificateId)
                .orElseThrow(() -> notFound());
        authorize(certificate, principal);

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
                .orElseThrow(() -> notFound());
        Application application = certificate.getApplication();
        return new CertificateVerificationResponse(
                certificate.getSerial(),
                displayName(application.getStudent()),
                application.getStudent().getStudentNumber(),
                application.getInternship().getCompany().getCompanyName(),
                application.getInternship().getPositionTitle(),
                completedHours(application.getId()),
                certificate.getIssuedAt(),
                true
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
                "/api/v1/certificates/" + certificate.getId() + "/download"
        );
    }

    private void authorize(Certificate certificate, AuthPrincipal principal) {
        if (principal == null) {
            throw forbidden();
        }
        if (principal.role() == com.citu.ojt.user.domain.Role.COORDINATOR
                || principal.role() == com.citu.ojt.user.domain.Role.ADMIN) {
            return;
        }

        Application application = certificate.getApplication();
        if (principal.role() == com.citu.ojt.user.domain.Role.STUDENT
                && application.getStudent().getUser().getId().equals(principal.userId())) {
            return;
        }
        if (principal.role() == com.citu.ojt.user.domain.Role.COMPANY
                && certificate.getIssuedBy() != null
                && certificate.getIssuedBy().getId().equals(principal.userId())) {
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
        return application.getInternship().getRequiredHours() == null
                ? DEFAULT_REQUIRED_HOURS
                : application.getInternship().getRequiredHours().doubleValue();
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

    private String displayName(com.citu.ojt.user.domain.User user) {
        return displayName(user, user.getEmail());
    }

    private String displayName(com.citu.ojt.user.domain.User user, String fallback) {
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
