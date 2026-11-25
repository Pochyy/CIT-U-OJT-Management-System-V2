package com.citu.ojt.coordinator.service;

import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.service.AttendanceService;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import com.citu.ojt.certificate.repository.CertificateRepository;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.coordinator.api.CoordinatorStatusRequest;
import com.citu.ojt.coordinator.api.CoordinatorVerificationRequest;
import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.enrollment.service.EnrollmentService;
import com.citu.ojt.internship.repository.InternshipRepository;
import com.citu.ojt.placement.service.PlacementService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.supervisor.repository.CompanySupervisorRepository;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CoordinatorDirectoryServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-05-01T00:00:00Z");

    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private InternshipRepository internshipRepository;
    @Mock
    private CertificateRepository certificateRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private DocumentService documentService;
    @Mock
    private AttendanceService attendanceService;
    @Mock
    private EnrollmentService enrollmentService;
    @Mock
    private PlacementService placementService;
    @Mock
    private CompanySupervisorRepository supervisorRepository;
    @Mock
    private AuditService auditService;

    private CoordinatorDirectoryService service;

    @BeforeEach
    void setUp() {
        service = new CoordinatorDirectoryService(
                studentProfileRepository,
                companyProfileRepository,
                userRepository,
                applicationRepository,
                internshipRepository,
                certificateRepository,
                refreshTokenRepository,
                documentService,
                attendanceService,
                enrollmentService,
                placementService,
                supervisorRepository,
                auditService,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(companyProfileRepository.save(any(CompanyProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(documentService.listForOwner(any(), any())).thenReturn(List.of());
        when(supervisorRepository.findByCompany_IdOrderByLastNameAscFirstNameAsc(any()))
                .thenReturn(List.of());
        when(applicationRepository.findByStudent_IdOrderByAppliedAtDesc(any())).thenReturn(List.of());
        when(applicationRepository.findByInternship_Company_IdOrderByAppliedAtDesc(any())).thenReturn(List.of());
        when(certificateRepository.findByApplication_Student_IdOrderByIssuedAtDesc(any())).thenReturn(List.of());
        when(certificateRepository.findByIssuedBy_IdOrderByIssuedAtDesc(any())).thenReturn(List.of());
        when(internshipRepository.findByCompany_IdOrderByCreatedAtDesc(any())).thenReturn(List.of());
    }

    @Test
    void listsStudentsWithPagination() {
        StudentProfile student = student(1L, 10L, "2026-0001");
        when(studentProfileRepository.search(any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(student)));

        var result = service.listStudents(null, null, null, 0, 20);

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).studentNumber()).isEqualTo("2026-0001");
    }

    @Test
    void returnsStudentDetail() {
        StudentProfile student = student(1L, 10L, "2026-0001");
        when(studentProfileRepository.findById(1L)).thenReturn(Optional.of(student));

        var detail = service.getStudent(1L);

        assertThat(detail.student().id()).isEqualTo(1L);
        assertThat(detail.applications()).isEmpty();
        assertThat(detail.documents()).isEmpty();
        assertThat(detail.certificates()).isEmpty();
        assertThat(detail.progress()).isNull();
    }

    @Test
    void suspendsStudentAndRevokesSessions() {
        StudentProfile student = student(1L, 10L, "2026-0001");
        when(studentProfileRepository.findById(1L)).thenReturn(Optional.of(student));

        var updated = service.updateStudentStatus(
                1L, new CoordinatorStatusRequest(UserStatus.SUSPENDED, "Policy violation"), 99L);

        assertThat(updated.userStatus()).isEqualTo("SUSPENDED");
        assertThat(student.getUser().getStatus()).isEqualTo(UserStatus.SUSPENDED);
        verify(refreshTokenRepository).revokeAllForUser(eq(10L), any(LocalDateTime.class));
        verify(auditService).record(eq(99L), eq("STUDENT_STATUS"), eq("STUDENT"), eq(1L), any(), any());
    }

    @Test
    void verifiesCompany() {
        CompanyProfile company = company(2L, 20L, "Acme");
        when(companyProfileRepository.findById(2L)).thenReturn(Optional.of(company));

        var updated = service.updateCompanyVerification(
                2L, new CoordinatorVerificationRequest("VERIFIED", "Documents complete"), 99L);

        assertThat(updated.verificationStatus()).isEqualTo("VERIFIED");
        assertThat(company.getVerifiedAt()).isNotNull();
        verify(auditService).record(eq(99L), eq("COMPANY_VERIFICATION"), eq("COMPANY"), eq(2L), any(), any());
    }

    @Test
    void returnsCompanyDetail() {
        CompanyProfile company = company(2L, 20L, "Acme");
        when(companyProfileRepository.findById(2L)).thenReturn(Optional.of(company));

        var detail = service.getCompany(2L);

        assertThat(detail.company().companyName()).isEqualTo("Acme");
        assertThat(detail.postings()).isEmpty();
        assertThat(detail.applications()).isEmpty();
        assertThat(detail.documents()).isEmpty();
        assertThat(detail.certificates()).isEmpty();
    }

    private StudentProfile student(Long id, Long userId, String studentNumber) {
        User user = new User();
        user.setId(userId);
        user.setRole(Role.STUDENT);
        user.setStatus(UserStatus.ACTIVE);
        user.setFirstName("Demo");
        user.setLastName("Student");

        StudentProfile student = new StudentProfile();
        student.setId(id);
        student.setUser(user);
        student.setStudentNumber(studentNumber);
        student.setProgram("BSIT");
        student.setYearLevel(4);
        student.setVerificationStatus("VERIFIED");
        return student;
    }

    private CompanyProfile company(Long id, Long userId, String name) {
        User user = new User();
        user.setId(userId);
        user.setRole(Role.COMPANY);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmail("hr@acme.com");

        CompanyProfile company = new CompanyProfile();
        company.setId(id);
        company.setUser(user);
        company.setCompanyName(name);
        company.setVerificationStatus("PENDING");
        return company;
    }
}
