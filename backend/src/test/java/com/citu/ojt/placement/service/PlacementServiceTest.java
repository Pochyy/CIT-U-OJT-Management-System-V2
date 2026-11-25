package com.citu.ojt.placement.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.service.AttendanceService;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.enrollment.domain.OjtEnrollment;
import com.citu.ojt.enrollment.service.EnrollmentService;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.placement.domain.Placement;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.supervisor.repository.CompanySupervisorRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PlacementServiceTest {

    @Mock
    private PlacementRepository placementRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private CompanySupervisorRepository supervisorRepository;
    @Mock
    private EnrollmentService enrollmentService;
    @Mock
    private AttendanceService attendanceService;
    @Mock
    private AuditService auditService;

    private PlacementService service;
    private Application application;

    @BeforeEach
    void setUp() {
        service = new PlacementService(
                placementRepository,
                applicationRepository,
                companyProfileRepository,
                supervisorRepository,
                enrollmentService,
                attendanceService,
                auditService,
                Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC)
        );
        application = application();
        when(placementRepository.findByApplication_Id(30L)).thenReturn(Optional.empty());
        when(enrollmentService.findOrCreateForActiveTerm(any())).thenReturn(new OjtEnrollment());
        when(placementRepository.save(any(Placement.class)))
                .thenAnswer(invocation -> {
                    Placement placement = invocation.getArgument(0);
                    placement.setId(40L);
                    return placement;
                });
    }

    @Test
    void createsPlacementForAcceptedApplication() {
        Placement placement = service.ensureForAcceptedApplication(application, 3L);

        assertThat(placement.getId()).isEqualTo(40L);
        assertThat(placement.getStartDate()).isEqualTo(LocalDate.of(2026, 6, 15));
        assertThat(placement.getStatus().name()).isEqualTo("ACTIVE");
        verify(placementRepository).save(any(Placement.class));
        verify(auditService).record(eq(3L), eq("PLACEMENT_CREATE"), eq("PLACEMENT"), eq(40L), any(), any());
    }

    private Application application() {
        User studentUser = new User();
        studentUser.setId(2L);
        studentUser.setRole(Role.STUDENT);
        studentUser.setFirstName("Demo");
        studentUser.setLastName("Student");

        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);
        student.setStudentNumber("2026-0001");

        CompanyProfile company = new CompanyProfile();
        company.setId(1L);
        company.setCompanyName("Acme");

        Internship internship = new Internship();
        ReflectionTestUtils.setField(internship, "id", 20L);
        internship.setCompany(company);
        internship.setPositionTitle("Developer Intern");
        internship.setStartDate(LocalDate.of(2026, 6, 15));
        internship.setDeadline(LocalDate.of(2026, 6, 1));
        internship.setStatus(com.citu.ojt.internship.domain.InternshipStatus.OPEN);

        Application value = new Application();
        ReflectionTestUtils.setField(value, "id", 30L);
        value.setStudent(student);
        value.setInternship(internship);
        value.setStatus(ApplicationStatus.ACCEPTED);
        return value;
    }
}
