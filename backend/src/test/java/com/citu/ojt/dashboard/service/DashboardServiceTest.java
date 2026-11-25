package com.citu.ojt.dashboard.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.api.StudentAttendanceSummary;
import com.citu.ojt.attendance.service.AttendanceService;
import com.citu.ojt.audit.AuditQueryService;
import com.citu.ojt.certificate.repository.CertificateRepository;
import com.citu.ojt.common.api.PageResponse;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.document.api.DocumentView;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.domain.DocumentStatus;
import com.citu.ojt.document.repository.DocumentRepository;
import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.enrollment.repository.OjtEnrollmentRepository;
import com.citu.ojt.enrollment.service.EnrollmentService;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import com.citu.ojt.internship.repository.InternshipRepository;
import com.citu.ojt.notification.repository.NotificationRepository;
import com.citu.ojt.placement.domain.PlacementStatus;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.placement.service.PlacementService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.supervisor.repository.CompanySupervisorRepository;
import com.citu.ojt.term.repository.AcademicTermRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardServiceTest {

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
    private DocumentRepository documentRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private DocumentService documentService;
    @Mock
    private AttendanceService attendanceService;
    @Mock
    private EnrollmentService enrollmentService;
    @Mock
    private PlacementService placementService;
    @Mock
    private OjtEnrollmentRepository enrollmentRepository;
    @Mock
    private PlacementRepository placementRepository;
    @Mock
    private CompanySupervisorRepository supervisorRepository;
    @Mock
    private AcademicTermRepository termRepository;
    @Mock
    private AuditQueryService auditQueryService;

    private DashboardService service;

    @BeforeEach
    void setUp() {
        service = new DashboardService(
                studentProfileRepository,
                companyProfileRepository,
                userRepository,
                applicationRepository,
                internshipRepository,
                certificateRepository,
                documentRepository,
                notificationRepository,
                documentService,
                attendanceService,
                enrollmentService,
                placementService,
                enrollmentRepository,
                placementRepository,
                supervisorRepository,
                termRepository,
                auditQueryService
        );
        when(documentService.listForOwner(any(), any())).thenReturn(List.of());
        when(enrollmentService.currentForStudent(any())).thenReturn(null);
        when(placementService.currentForStudent(any())).thenReturn(null);
        when(termRepository.findFirstByActiveTrue()).thenReturn(java.util.Optional.empty());
        when(certificateRepository.findByApplication_Student_IdOrderByIssuedAtDesc(any())).thenReturn(List.of());
        when(certificateRepository.findByIssuedBy_IdOrderByIssuedAtDesc(any())).thenReturn(List.of());
        when(applicationRepository.findByStudent_IdOrderByAppliedAtDesc(any())).thenReturn(List.of());
        when(applicationRepository.findByInternship_Company_IdOrderByAppliedAtDesc(any())).thenReturn(List.of());
        when(applicationRepository.findByStatusOrderByDecidedAtDesc(any())).thenReturn(List.of());
        when(notificationRepository.countByUserIdAndReadAtIsNull(any())).thenReturn(0L);
        when(internshipRepository.findByCompany_IdOrderByCreatedAtDesc(any())).thenReturn(List.of());
        when(auditQueryService.search(any(), any(), any(), any(), any(), eq(0), eq(6)))
                .thenReturn(new PageResponse<>(List.of(), 0, 6, 0, 0));
    }

    @Test
    void buildsStudentDashboard() {
        StudentProfile student = student();
        when(studentProfileRepository.findByUser_Id(1L)).thenReturn(Optional.of(student));
        when(applicationRepository.findByStudent_IdOrderByAppliedAtDesc(10L)).thenReturn(List.of(
                application(student, ApplicationStatus.SUBMITTED),
                application(student, ApplicationStatus.ACCEPTED)
        ));
        when(documentService.listForOwner(DocumentOwnerType.STUDENT, 10L)).thenReturn(List.of(
                document("VERIFIED", true),
                document("PENDING", true),
                document("PENDING", false)
        ));
        when(attendanceService.progressForStudent(10L)).thenReturn(progress());
        when(notificationRepository.countByUserIdAndReadAtIsNull(1L)).thenReturn(3L);
        when(internshipRepository.countByStatus(InternshipStatus.OPEN)).thenReturn(4L);

        var response = service.student(1L);

        assertThat(response.studentNumber()).isEqualTo("2026-0001");
        assertThat(response.applicationsTotal()).isEqualTo(2);
        assertThat(response.applicationsAccepted()).isEqualTo(1);
        assertThat(response.documentsRequired()).isEqualTo(3);
        assertThat(response.documentsUploaded()).isEqualTo(2);
        assertThat(response.documentsVerified()).isEqualTo(1);
        assertThat(response.documentsPending()).isEqualTo(1);
        assertThat(response.unreadNotifications()).isEqualTo(3);
        assertThat(response.openPostings()).isEqualTo(4);
        assertThat(response.progress()).isNotNull();
    }

    @Test
    void buildsCompanyDashboard() {
        CompanyProfile company = company();
        Internship open = internship(company, InternshipStatus.OPEN, 5, 2);
        Internship draft = internship(company, InternshipStatus.DRAFT, 3, 0);
        when(companyProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(company));
        when(internshipRepository.findByCompany_IdOrderByCreatedAtDesc(20L)).thenReturn(List.of(open, draft));
        when(applicationRepository.findByInternship_Company_IdOrderByAppliedAtDesc(20L)).thenReturn(List.of(
                application(student(), ApplicationStatus.SUBMITTED),
                application(student(), ApplicationStatus.ACCEPTED)
        ));
        when(documentService.listForOwner(DocumentOwnerType.COMPANY, 20L)).thenReturn(List.of(
                document("VERIFIED", true),
                document("PENDING", true)
        ));
        when(notificationRepository.countByUserIdAndReadAtIsNull(2L)).thenReturn(1L);

        var response = service.company(2L);

        assertThat(response.companyName()).isEqualTo("Acme");
        assertThat(response.postingsTotal()).isEqualTo(2);
        assertThat(response.postingsOpen()).isEqualTo(1);
        assertThat(response.totalSlots()).isEqualTo(8);
        assertThat(response.acceptedSlots()).isEqualTo(2);
        assertThat(response.applicationsTotal()).isEqualTo(2);
        assertThat(response.documentsVerified()).isEqualTo(1);
        assertThat(response.documentsPending()).isEqualTo(1);
    }

    @Test
    void identifiesAtRiskStudentsForCoordinator() {
        StudentProfile student = student();
        Application application = application(student, ApplicationStatus.ACCEPTED);
        when(applicationRepository.findByStatusOrderByDecidedAtDesc(ApplicationStatus.ACCEPTED))
                .thenReturn(List.of(application));
        when(attendanceService.progressForStudent(10L)).thenReturn(progress());
        when(userRepository.countByRole(Role.STUDENT)).thenReturn(10L);
        when(companyProfileRepository.count()).thenReturn(4L);
        when(companyProfileRepository.countByVerificationStatus("PENDING")).thenReturn(2L);
        when(documentRepository.countByStatus(DocumentStatus.PENDING)).thenReturn(3L);
        when(internshipRepository.countByStatus(InternshipStatus.OPEN)).thenReturn(5L);
        when(applicationRepository.countByStatus(ApplicationStatus.ACCEPTED)).thenReturn(6L);
        when(certificateRepository.count()).thenReturn(2L);
        when(placementRepository.countByStatus(PlacementStatus.ACTIVE)).thenReturn(5L);
        when(enrollmentRepository.countByStatus(any())).thenReturn(8L);
        when(supervisorRepository.count()).thenReturn(3L);

        var response = service.coordinator();

        assertThat(response.students()).isEqualTo(10);
        assertThat(response.pendingCompanies()).isEqualTo(2);
        assertThat(response.activePlacements()).isEqualTo(5);
        assertThat(response.activeEnrollments()).isEqualTo(8);
        assertThat(response.atRisk()).hasSize(1);
        assertThat(response.atRisk().get(0).progressPercent()).isEqualTo(10);
    }

    private StudentProfile student() {
        User user = new User();
        user.setId(1L);
        user.setRole(Role.STUDENT);
        user.setFirstName("Demo");
        user.setLastName("Student");

        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setUser(user);
        student.setStudentNumber("2026-0001");
        student.setProgram("BSIT");
        student.setYearLevel(4);
        student.setVerificationStatus("VERIFIED");
        return student;
    }

    private CompanyProfile company() {
        User user = new User();
        user.setId(2L);
        user.setRole(Role.COMPANY);
        user.setEmail("hr@acme.com");

        CompanyProfile company = new CompanyProfile();
        company.setId(20L);
        company.setUser(user);
        company.setCompanyName("Acme");
        company.setVerificationStatus("VERIFIED");
        company.setMoaValidFrom(LocalDate.now().minusMonths(1));
        company.setMoaValidUntil(LocalDate.now().plusYears(1));
        return company;
    }

    private Internship internship(CompanyProfile company, InternshipStatus status, int slots, int accepted) {
        Internship internship = new Internship();
        internship.setCompany(company);
        internship.setPositionTitle("Developer Intern");
        internship.setDepartment("IT");
        internship.setDescription("Build things");
        internship.setTotalSlots(slots);
        internship.setAcceptedCount(accepted);
        internship.setRequiredHours(BigDecimal.valueOf(486));
        internship.setWorkSetup("ONSITE");
        internship.setStartDate(LocalDate.now());
        internship.setDeadline(LocalDate.now().plusMonths(1));
        internship.setStatus(status);
        return internship;
    }

    private Application application(StudentProfile student, ApplicationStatus status) {
        Internship internship = internship(company(), InternshipStatus.OPEN, 5, 0);
        Application application = new Application();
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(status);
        return application;
    }

    private DocumentView document(String status, boolean uploaded) {
        return new DocumentView(
                1L, "DOC", "Document", null, true, status, uploaded,
                uploaded ? "file.pdf" : null, "application/pdf", 100L,
                uploaded ? "2026-01-01T00:00:00" : null, null, null, null
        );
    }

    private StudentAttendanceSummary progress() {
        return new StudentAttendanceSummary(
                1L, "Developer Intern", "Acme", LocalDate.now(), 100, 10,
                10, 2, 0, 8, 0, 20, 10, "PRESENT", null, null, true, false
        );
    }
}
