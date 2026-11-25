package com.citu.ojt.completion.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.completion.api.CompletionSignoffRequest;
import com.citu.ojt.completion.domain.CompletionSignoff;
import com.citu.ojt.completion.repository.CompletionSignoffRepository;
import com.citu.ojt.document.api.DocumentView;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.evaluation.domain.EvaluationRole;
import com.citu.ojt.evaluation.repository.EvaluationRepository;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.student.domain.StudentProfile;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CompletionServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private PlacementRepository placementRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private DocumentService documentService;
    @Mock
    private EvaluationRepository evaluationRepository;
    @Mock
    private CompletionSignoffRepository signoffRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OjtAccessService accessService;
    @Mock
    private AuditService auditService;

    private CompletionService completionService;
    private Application application;

    @BeforeEach
    void setUp() {
        completionService = new CompletionService(
                applicationRepository,
                placementRepository,
                attendanceRepository,
                documentService,
                evaluationRepository,
                signoffRepository,
                userRepository,
                accessService,
                auditService,
                Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC)
        );

        User studentUser = new User();
        studentUser.setId(2L);
        studentUser.setFirstName("Demo");
        studentUser.setLastName("Student");
        studentUser.setRole(Role.STUDENT);

        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setStudentNumber("2026-0001");
        student.setUser(studentUser);

        User companyUser = new User();
        companyUser.setId(3L);
        companyUser.setFirstName("Demo");
        companyUser.setLastName("Company");
        companyUser.setRole(Role.COMPANY);

        CompanyProfile company = new CompanyProfile();
        company.setId(1L);
        company.setCompanyName("Demo Partner Company");
        company.setUser(companyUser);

        Internship internship = new Internship();
        ReflectionTestUtils.setField(internship, "id", 20L);
        internship.setCompany(company);
        internship.setPositionTitle("Software Engineering Intern");
        internship.setRequiredHours(BigDecimal.valueOf(486));
        internship.setStartDate(LocalDate.of(2026, 3, 2));

        application = new Application();
        ReflectionTestUtils.setField(application, "id", 30L);
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(ApplicationStatus.ACCEPTED);
        application.setAppliedAt(LocalDateTime.of(2026, 2, 1, 0, 0));

        User coordinator = new User();
        coordinator.setId(1L);
        coordinator.setFirstName("OJT");
        coordinator.setLastName("Coordinator");
        coordinator.setRole(Role.COORDINATOR);

        when(applicationRepository.findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
                10L, ApplicationStatus.ACCEPTED)).thenReturn(Optional.of(application));
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));
        when(documentService.listForOwner(DocumentOwnerType.STUDENT, 10L))
                .thenReturn(List.of(new DocumentView(
                        1L, "RESUME", "Resume", null, true, "VERIFIED", true,
                        "resume.pdf", "application/pdf", 100L,
                        "2026-01-01T00:00:00", "2026-01-02T00:00:00", null, "/download")));
        when(placementRepository.findByApplication_Id(30L)).thenReturn(Optional.empty());
        when(attendanceRepository.findByApplication_IdOrderByWorkDateAsc(30L))
                .thenReturn(List.of(completedSession()));
        when(evaluationRepository.existsByApplication_IdAndEvaluatorRole(
                30L, EvaluationRole.STUDENT)).thenReturn(true);
        when(evaluationRepository.existsByApplication_IdAndEvaluatorRole(
                30L, EvaluationRole.SUPERVISOR)).thenReturn(true);
        when(evaluationRepository.existsByApplication_IdAndEvaluatorRole(
                30L, EvaluationRole.COORDINATOR)).thenReturn(true);
        when(userRepository.getReferenceById(1L)).thenReturn(coordinator);
    }

    @Test
    void reportsAllChecklistItemsCompleteButNotSignedOff() {
        when(signoffRepository.findByApplication_Id(30L)).thenReturn(Optional.empty());

        var status = completionService.statusForStudent(10L);

        assertThat(status.documentsVerified()).isTrue();
        assertThat(status.hoursComplete()).isTrue();
        assertThat(status.evaluationsComplete()).isTrue();
        assertThat(status.signedOff()).isFalse();
        assertThat(status.completedHours()).isEqualTo(486.0);
    }

    @Test
    void signsOffWhenEveryRequirementIsComplete() {
        AtomicReference<CompletionSignoff> stored = new AtomicReference<>();
        when(signoffRepository.findByApplication_Id(30L))
                .thenAnswer(invocation -> Optional.ofNullable(stored.get()));
        when(signoffRepository.save(any(CompletionSignoff.class))).thenAnswer(invocation -> {
            CompletionSignoff signoff = invocation.getArgument(0);
            ReflectionTestUtils.setField(signoff, "id", 90L);
            stored.set(signoff);
            return signoff;
        });

        var status = completionService.signoff(
                10L,
                new CompletionSignoffRequest(true, true, "Cleared with the OJT office."),
                1L
        );

        assertThat(status.exitInterviewComplete()).isTrue();
        assertThat(status.clearanceComplete()).isTrue();
        assertThat(status.signedOff()).isTrue();
        assertThat(status.signedOffBy()).isEqualTo("OJT Coordinator");
        assertThat(status.notes()).isEqualTo("Cleared with the OJT office.");
    }

    @Test
    void blocksSignoffWhenEvaluationsAreIncomplete() {
        when(signoffRepository.findByApplication_Id(30L)).thenReturn(Optional.empty());
        when(evaluationRepository.existsByApplication_IdAndEvaluatorRole(
                30L, EvaluationRole.COORDINATOR)).thenReturn(false);

        assertThatThrownBy(() -> completionService.signoff(
                10L,
                new CompletionSignoffRequest(true, true, null),
                1L
        ))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("COMPLETION_INCOMPLETE"));
    }

    private AttendanceSession completedSession() {
        AttendanceSession session = new AttendanceSession();
        session.setApplication(application);
        session.setWorkDate(LocalDate.of(2026, 3, 2));
        session.setStatus(com.citu.ojt.attendance.domain.AttendanceStatus.PRESENT);
        session.setMinutesWorked(29160);
        return session;
    }
}
