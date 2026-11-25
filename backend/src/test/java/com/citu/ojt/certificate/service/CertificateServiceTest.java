package com.citu.ojt.certificate.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.certificate.domain.Certificate;
import com.citu.ojt.certificate.repository.CertificateRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.completion.service.CompletionService;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.storage.StorageService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CertificateServiceTest {

    @Mock
    private CertificateRepository certificateRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private PlacementRepository placementRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private StorageService storageService;
    @Mock
    private CertificatePdfService pdfService;
    @Mock
    private CompletionService completionService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditService auditService;

    private CertificateService certificateService;
    private User companyUser;
    private CompanyProfile company;
    private User studentUser;
    private StudentProfile student;
    private Application application;

    @BeforeEach
    void setUp() {
        certificateService = new CertificateService(
                certificateRepository,
                applicationRepository,
                attendanceRepository,
                placementRepository,
                studentProfileRepository,
                companyProfileRepository,
                userRepository,
                storageService,
                pdfService,
                completionService,
                notificationService,
                auditService,
                Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC),
                "http://localhost:5174"
        );

        companyUser = user(3L, "company@example.com", "Demo", "Company", Role.COMPANY);
        studentUser = user(2L, null, "Demo", "Student", Role.STUDENT);

        company = new CompanyProfile();
        company.setId(1L);
        company.setUser(companyUser);
        company.setCompanyName("Demo Partner Company");

        student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);
        student.setStudentNumber("2026-0001");
        student.setVerificationStatus("VERIFIED");

        var internship = new com.citu.ojt.internship.domain.Internship();
        ReflectionTestUtils.setField(internship, "id", 20L);
        internship.setCompany(company);
        internship.setPositionTitle("Software Engineering Intern");
        internship.setDepartment("IT");
        internship.setDescription("Description");
        internship.setRequiredSkills(List.of("Java"));
        internship.setTotalSlots(1);
        internship.setAcceptedCount(1);
        internship.setRequiredHours(BigDecimal.valueOf(486));
        internship.setWorkSetup("Hybrid");
        internship.setStartDate(LocalDate.of(2026, 3, 2));
        internship.setDeadline(LocalDate.of(2026, 2, 20));
        internship.setStatus(com.citu.ojt.internship.domain.InternshipStatus.CLOSED);

        application = new Application();
        ReflectionTestUtils.setField(application, "id", 30L);
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(ApplicationStatus.ACCEPTED);
        application.setAppliedAt(LocalDateTime.of(2026, 2, 1, 0, 0));

        when(companyProfileRepository.findByUser_Id(3L)).thenReturn(Optional.of(company));
        when(studentProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(student));
        when(userRepository.getReferenceById(any())).thenReturn(companyUser);
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));
        when(applicationRepository.findByInternship_Company_IdAndStatusOrderByAppliedAtDesc(
                1L, ApplicationStatus.ACCEPTED)).thenReturn(List.of(application));
        when(certificateRepository.findByApplication_IdAndRevokedAtIsNull(30L)).thenReturn(Optional.empty());
        when(certificateRepository.findFirstByApplication_IdOrderByIssuedAtDesc(30L))
                .thenReturn(Optional.empty());
        when(completionService.isSignedOff(30L)).thenReturn(true);
        when(certificateRepository.existsBySerial(any())).thenReturn(false);
        when(certificateRepository.existsByVerificationCode(any())).thenReturn(false);
        when(certificateRepository.save(any(Certificate.class))).thenAnswer(invocation -> {
            Certificate certificate = invocation.getArgument(0);
            ReflectionTestUtils.setField(certificate, "id", 40L);
            return certificate;
        });
        when(attendanceRepository.findByApplication_IdOrderByWorkDateAsc(30L))
                .thenReturn(List.of(completedSession()));
        when(pdfService.generate(any(), any(), any(), any(), any(Double.class), any(), any(), any(), any(), any()))
                .thenReturn("%PDF-1.4 certificate".getBytes());
        when(storageService.store(any(), any(), any()))
                .thenReturn(new StorageService.StoredObject("cert-key.pdf", "checksum", 100L));
    }

    @Test
    void listsEligibleIntern() {
        var eligible = certificateService.eligibleForCompany(3L);

        assertThat(eligible).hasSize(1);
        assertThat(eligible.get(0).eligible()).isTrue();
        assertThat(eligible.get(0).issued()).isFalse();
        assertThat(eligible.get(0).completionSignedOff()).isTrue();
        assertThat(eligible.get(0).completedHours()).isEqualTo(486.0);
    }

    @Test
    void issuesCertificateWhenHoursAreComplete() {
        var response = certificateService.issue(3L, 30L);

        assertThat(response.id()).isEqualTo(40L);
        assertThat(response.serial()).startsWith("CITU-OJT-2026-");
        assertThat(response.verificationCode()).hasSize(10);
        assertThat(response.downloadUrl()).contains("/api/v1/certificates/40/download");
        verify(storageService).store(any(), any(), eq("application/pdf"));
        verify(notificationService).create(
                eq(2L), eq("CERTIFICATE_ISSUED"), any(), any(), eq("CERTIFICATE"), eq(40L));
    }

    @Test
    void bulkIssuesEverySignedOffIntern() {
        when(applicationRepository.findByStatusOrderByDecidedAtDesc(ApplicationStatus.ACCEPTED))
                .thenReturn(List.of(application));

        var issued = certificateService.bulkIssueForCoordinator(1L);

        assertThat(issued).hasSize(1);
        assertThat(issued.get(0).applicationId()).isEqualTo(30L);
    }

    @Test
    void linksTheLatestRevokedCertificateWhenIssuingAgain() {
        Certificate revoked = certificate();
        revoked.setRevokedAt(LocalDateTime.of(2026, 7, 1, 0, 0));
        when(certificateRepository.findFirstByApplication_IdOrderByIssuedAtDesc(30L))
                .thenReturn(Optional.of(revoked));

        var response = certificateService.issue(3L, 30L);

        assertThat(response.revoked()).isFalse();
        assertThat(response.replacesCertificateId()).isEqualTo(40L);
    }

    @Test
    void blocksCertificateWhenHoursAreIncomplete() {
        AttendanceSession session = completedSession();
        session.setMinutesWorked(60);
        when(attendanceRepository.findByApplication_IdOrderByWorkDateAsc(30L))
                .thenReturn(List.of(session));

        assertThatThrownBy(() -> certificateService.issue(3L, 30L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("HOURS_INCOMPLETE"));
    }

    @Test
    void blocksDuplicateCertificate() {
        Certificate existing = new Certificate();
        ReflectionTestUtils.setField(existing, "id", 40L);
        when(certificateRepository.findByApplication_IdAndRevokedAtIsNull(30L))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> certificateService.issue(3L, 30L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("CERTIFICATE_EXISTS"));
    }

    @Test
    void verifiesCertificateCode() {
        Certificate certificate = certificate();
        when(certificateRepository.findByVerificationCodeIgnoreCase("ABCDEF1234"))
                .thenReturn(Optional.of(certificate));

        var response = certificateService.verify("ABCDEF1234");

        assertThat(response.valid()).isTrue();
        assertThat(response.revoked()).isFalse();
        assertThat(response.studentNumber()).isEqualTo("2026-0001");
        assertThat(response.companyName()).isEqualTo("Demo Partner Company");
    }

    @Test
    void verifiesRevokedCertificateAsInvalid() {
        Certificate certificate = certificate();
        certificate.setRevokedAt(LocalDateTime.of(2026, 7, 1, 0, 0));
        certificate.setRevocationReason("Issued in error");
        when(certificateRepository.findByVerificationCodeIgnoreCase("ABCDEF1234"))
                .thenReturn(Optional.of(certificate));

        var response = certificateService.verify("ABCDEF1234");

        assertThat(response.valid()).isFalse();
        assertThat(response.revoked()).isTrue();
        assertThat(response.revocationReason()).isEqualTo("Issued in error");
    }

    @Test
    void revokesActiveCertificateWithReason() {
        Certificate certificate = certificate();
        when(certificateRepository.findById(40L)).thenReturn(Optional.of(certificate));

        var response = certificateService.revoke(40L, "Duplicate issuance", 1L);

        assertThat(response.revoked()).isTrue();
        assertThat(response.revocationReason()).isEqualTo("Duplicate issuance");
        assertThat(certificate.getRevokedAt()).isNotNull();
        verify(notificationService).create(
                eq(2L), eq("CERTIFICATE_REVOKED"), any(), any(), eq("CERTIFICATE"), eq(40L));
    }

    @Test
    void blocksDuplicateRevocation() {
        Certificate certificate = certificate();
        certificate.setRevokedAt(LocalDateTime.of(2026, 7, 1, 0, 0));
        when(certificateRepository.findById(40L)).thenReturn(Optional.of(certificate));

        assertThatThrownBy(() -> certificateService.revoke(40L, "Again", 1L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("CERTIFICATE_ALREADY_REVOKED"));
    }

    @Test
    void reissuesActiveCertificateAsReplacement() {
        Certificate certificate = certificate();
        when(certificateRepository.findById(40L)).thenReturn(Optional.of(certificate));

        var response = certificateService.reissue(40L, "Corrected name", 1L);

        assertThat(response.revoked()).isFalse();
        assertThat(response.replacesCertificateId()).isEqualTo(40L);
        verify(storageService, times(1)).store(any(), any(), eq("application/pdf"));
    }

    @Test
    void replacesAnAlreadyRevokedCertificate() {
        Certificate certificate = certificate();
        certificate.setRevokedAt(LocalDateTime.of(2026, 7, 1, 0, 0));
        certificate.setRevocationReason("Issued in error");
        when(certificateRepository.findById(40L)).thenReturn(Optional.of(certificate));

        var response = certificateService.reissue(40L, null, 1L);

        assertThat(response.revoked()).isFalse();
        assertThat(response.replacesCertificateId()).isEqualTo(40L);
        verify(storageService, times(1)).store(any(), any(), eq("application/pdf"));
    }

    @Test
    void blocksIssueWithoutCompletionSignoff() {
        when(completionService.isSignedOff(30L)).thenReturn(false);

        assertThatThrownBy(() -> certificateService.issue(3L, 30L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("COMPLETION_INCOMPLETE"));
    }

    @Test
    void blocksDownloadForRevokedCertificate() {
        Certificate certificate = certificate();
        certificate.setRevokedAt(LocalDateTime.of(2026, 7, 1, 0, 0));
        when(certificateRepository.findById(40L)).thenReturn(Optional.of(certificate));

        assertThatThrownBy(() -> certificateService.download(
                40L,
                new com.citu.ojt.security.AuthPrincipal(2L, "student@example.com", Role.STUDENT)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("CERTIFICATE_REVOKED"));
    }

    private Certificate certificate() {
        Certificate certificate = new Certificate();
        ReflectionTestUtils.setField(certificate, "id", 40L);
        certificate.setApplication(application);
        certificate.setSerial("CITU-OJT-2026-ABCDEF12");
        certificate.setVerificationCode("ABCDEF1234");
        certificate.setIssuedBy(companyUser);
        certificate.setIssuedAt(LocalDateTime.of(2026, 6, 1, 0, 0));
        certificate.setPdfKey("cert-key.pdf");
        return certificate;
    }

    private AttendanceSession completedSession() {
        AttendanceSession session = new AttendanceSession();
        session.setApplication(application);
        session.setWorkDate(LocalDate.of(2026, 3, 2));
        session.setStatus(com.citu.ojt.attendance.domain.AttendanceStatus.PRESENT);
        session.setMinutesWorked(29160);
        return session;
    }

    private User user(Long id, String email, String first, String last, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setFirstName(first);
        user.setLastName(last);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }
}
