package com.citu.ojt.attendance.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.domain.AttendanceStatus;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.config.AttendanceProperties;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import com.citu.ojt.leave.repository.LeaveRequestRepository;
import com.citu.ojt.placement.repository.PlacementRepository;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.term.repository.TermHolidayRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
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
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AttendanceServiceTest {

    private static final ZoneId MANILA = ZoneId.of("Asia/Manila");

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private PlacementRepository placementRepository;
    @Mock
    private TermHolidayRepository holidayRepository;
    @Mock
    private LeaveRequestRepository leaveRepository;
    @Mock
    private AuditService auditService;

    private StudentProfile student;
    private Internship internship;
    private Application application;

    @BeforeEach
    void setUp() {
        User studentUser = new User();
        studentUser.setId(2L);
        studentUser.setFirstName("Demo");
        studentUser.setLastName("Student");
        studentUser.setRole(Role.STUDENT);
        studentUser.setStatus(UserStatus.ACTIVE);

        student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);
        student.setStudentNumber("2026-0001");
        student.setVerificationStatus("VERIFIED");

        User companyUser = new User();
        companyUser.setId(3L);
        companyUser.setEmail("company@example.com");
        companyUser.setRole(Role.COMPANY);

        CompanyProfile company = new CompanyProfile();
        company.setId(1L);
        company.setUser(companyUser);
        company.setCompanyName("Demo Partner Company");

        internship = new Internship();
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
        internship.setStatus(InternshipStatus.CLOSED);

        application = new Application();
        ReflectionTestUtils.setField(application, "id", 30L);
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(ApplicationStatus.ACCEPTED);
        application.setAppliedAt(java.time.LocalDateTime.of(2026, 2, 1, 0, 0));

        when(studentProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(student));
        when(applicationRepository.findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
                10L, ApplicationStatus.ACCEPTED)).thenReturn(Optional.of(application));
        when(applicationRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(application));
        when(attendanceRepository.save(any(AttendanceSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(placementRepository.findByApplication_Id(30L)).thenReturn(Optional.empty());
        when(holidayRepository.findByTerm_IdAndHolidayDateBetween(any(), any(), any()))
                .thenReturn(List.of());
        when(leaveRepository.findByApplication_IdAndStatus(any(), any())).thenReturn(List.of());
    }

    @Test
    void clocksInOnTimeAndIsIdempotent() {
        AttendanceService service = serviceAt("2026-03-02T01:00:00Z");
        when(attendanceRepository.findByApplication_IdAndWorkDate(30L, LocalDate.of(2026, 3, 2)))
                .thenReturn(Optional.empty());

        var first = service.clockIn(2L);
        assertThat(first.status()).isEqualTo("PRESENT");
        assertThat(first.timeIn()).isEqualTo("09:00 AM");

        AttendanceSession existing = session(LocalDate.of(2026, 3, 2), LocalTime.of(9, 0));
        when(attendanceRepository.findByApplication_IdAndWorkDate(30L, LocalDate.of(2026, 3, 2)))
                .thenReturn(Optional.of(existing));

        var second = service.clockIn(2L);
        assertThat(second.timeIn()).isEqualTo("09:00 AM");
        verify(attendanceRepository).save(any(AttendanceSession.class));
    }

    @Test
    void marksLateClockIn() {
        AttendanceService service = serviceAt("2026-03-02T01:30:00Z");
        when(attendanceRepository.findByApplication_IdAndWorkDate(30L, LocalDate.of(2026, 3, 2)))
                .thenReturn(Optional.empty());

        var result = service.clockIn(2L);

        assertThat(result.status()).isEqualTo("LATE");
        assertThat(result.timeIn()).isEqualTo("09:30 AM");
    }

    @Test
    void clocksOutAndComputesMinutes() {
        AttendanceService service = serviceAt("2026-03-02T10:00:00Z");
        AttendanceSession existing = session(LocalDate.of(2026, 3, 2), LocalTime.of(9, 0));
        when(attendanceRepository.findByApplication_IdAndWorkDate(30L, LocalDate.of(2026, 3, 2)))
                .thenReturn(Optional.of(existing));

        var result = service.clockOut(2L);

        assertThat(result.timeOut()).isEqualTo("06:00 PM");
        assertThat(existing.getMinutesWorked()).isEqualTo(540);
    }

    @Test
    void clockOutIsIdempotent() {
        AttendanceService service = serviceAt("2026-03-02T10:00:00Z");
        AttendanceSession existing = session(LocalDate.of(2026, 3, 2), LocalTime.of(9, 0));
        existing.setTimeOut(LocalTime.of(18, 0));
        existing.setMinutesWorked(540);
        when(attendanceRepository.findByApplication_IdAndWorkDate(30L, LocalDate.of(2026, 3, 2)))
                .thenReturn(Optional.of(existing));

        var result = service.clockOut(2L);

        assertThat(result.timeOut()).isEqualTo("06:00 PM");
        verify(attendanceRepository, never()).save(any());
    }

    @Test
    void summaryCountsExpectedDaysAndAbsences() {
        AttendanceService service = serviceAt("2026-03-06T01:00:00Z");

        AttendanceSession monday = session(LocalDate.of(2026, 3, 2), LocalTime.of(8, 0));
        monday.setTimeOut(LocalTime.of(16, 0));
        monday.setMinutesWorked(480);
        monday.setStatus(AttendanceStatus.PRESENT);

        AttendanceSession tuesday = session(LocalDate.of(2026, 3, 3), LocalTime.of(9, 30));
        tuesday.setTimeOut(LocalTime.of(16, 30));
        tuesday.setMinutesWorked(420);
        tuesday.setStatus(AttendanceStatus.LATE);

        when(attendanceRepository.findByApplication_IdOrderByWorkDateAsc(30L))
                .thenReturn(List.of(monday, tuesday));
        when(attendanceRepository.findByApplication_IdAndWorkDate(30L, LocalDate.of(2026, 3, 6)))
                .thenReturn(Optional.empty());

        var response = service.studentAttendance(2L);

        assertThat(response.summary().expectedDays()).isEqualTo(5);
        assertThat(response.summary().presentDays()).isEqualTo(1);
        assertThat(response.summary().lateDays()).isEqualTo(1);
        assertThat(response.summary().absentDays()).isEqualTo(2);
        assertThat(response.summary().leaveDays()).isZero();
        assertThat(response.summary().completedHours()).isEqualTo(15.0);
        assertThat(response.summary().attendanceRate()).isEqualTo(40.0);
        assertThat(response.summary().canTimeIn()).isTrue();
    }

    @Test
    void coordinatorRangeShowsAbsences() {
        AttendanceService service = serviceAt("2026-03-06T01:00:00Z");
        AttendanceSession monday = session(LocalDate.of(2026, 3, 2), LocalTime.of(8, 0));
        monday.setTimeOut(LocalTime.of(16, 0));
        monday.setMinutesWorked(480);
        monday.setStatus(AttendanceStatus.PRESENT);

        when(applicationRepository.findByStatusOrderByDecidedAtDesc(ApplicationStatus.ACCEPTED))
                .thenReturn(List.of(application));
        when(attendanceRepository.findByWorkDateBetweenOrderByWorkDateAsc(
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 6)))
                .thenReturn(List.of(monday));
        when(attendanceRepository.findByApplication_IdOrderByWorkDateAsc(30L))
                .thenReturn(List.of(monday));

        var response = service.coordinatorAttendance(
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 6));

        assertThat(response.rows()).hasSize(1);
        assertThat(response.rows().get(0).days()).hasSize(5);
        assertThat(response.rows().get(0).presentDays()).isEqualTo(1);
        assertThat(response.rows().get(0).absentDays()).isEqualTo(3);
        assertThat(response.rows().get(0).days().get("2026-03-02").status()).isEqualTo("PRESENT");
        assertThat(response.rows().get(0).days().get("2026-03-03").status()).isEqualTo("ABSENT");
        assertThat(response.rows().get(0).days().get("2026-03-06").status()).isEqualTo("NOT_STARTED");
    }

    @Test
    void rejectsClockInWithoutAcceptedPlacement() {
        AttendanceService service = serviceAt("2026-03-02T01:00:00Z");
        when(applicationRepository.findFirstByStudent_IdAndStatusOrderByDecidedAtDesc(
                10L, ApplicationStatus.ACCEPTED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.clockIn(2L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("NO_ACTIVE_INTERNSHIP"));
    }

    private AttendanceService serviceAt(String instant) {
        Clock clock = Clock.fixed(Instant.parse(instant), MANILA);
        return new AttendanceService(
                applicationRepository,
                attendanceRepository,
                studentProfileRepository,
                placementRepository,
                holidayRepository,
                leaveRepository,
                new AttendanceProperties("Asia/Manila", LocalTime.of(9, 0)),
                auditService,
                clock
        );
    }

    private AttendanceSession session(LocalDate date, LocalTime timeIn) {
        AttendanceSession session = new AttendanceSession();
        session.setApplication(application);
        session.setWorkDate(date);
        session.setTimeIn(timeIn);
        session.setStatus(AttendanceStatus.PRESENT);
        return session;
    }
}
