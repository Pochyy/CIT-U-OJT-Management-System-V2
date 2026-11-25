package com.citu.ojt.timesheet.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.attendance.domain.AttendanceSession;
import com.citu.ojt.attendance.repository.AttendanceRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.timesheet.api.TimesheetReviewRequest;
import com.citu.ojt.timesheet.api.TimesheetSubmitRequest;
import com.citu.ojt.timesheet.domain.Timesheet;
import com.citu.ojt.timesheet.domain.TimesheetStatus;
import com.citu.ojt.timesheet.repository.TimesheetRepository;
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

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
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
class TimesheetServiceTest {

    @Mock
    private TimesheetRepository timesheetRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private OjtAccessService accessService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditService auditService;

    private TimesheetService service;
    private Application application;
    private CompanyProfile company;

    @BeforeEach
    void setUp() {
        service = new TimesheetService(
                timesheetRepository,
                attendanceRepository,
                accessService,
                notificationService,
                userRepository,
                auditService,
                Clock.fixed(Instant.parse("2026-06-08T00:00:00Z"), ZoneOffset.UTC)
        );
        application = application();
        company = application.getInternship().getCompany();
        when(accessService.requireAcceptedForStudent(2L)).thenReturn(application);
        when(accessService.requireCompany(3L)).thenReturn(company);
        when(timesheetRepository.save(any(Timesheet.class)))
                .thenAnswer(invocation -> {
                    Timesheet timesheet = invocation.getArgument(0);
                    if (timesheet.getId() == null) {
                        timesheet.setId(60L);
                    }
                    return timesheet;
                });
        when(userRepository.getReferenceById(3L)).thenReturn(company.getUser());
    }

    @Test
    void submitsCompletedWeekWithTotalMinutes() {
        AttendanceSession session = new AttendanceSession();
        session.setApplication(application);
        session.setWorkDate(LocalDate.of(2026, 6, 2));
        session.setMinutesWorked(480);
        when(timesheetRepository.findByApplication_IdAndWeekStart(30L, LocalDate.of(2026, 6, 1)))
                .thenReturn(Optional.empty());
        when(attendanceRepository.findByApplication_IdAndWorkDateBetweenOrderByWorkDateAsc(
                30L, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7)))
                .thenReturn(List.of(session));

        var response = service.submit(2L, new TimesheetSubmitRequest(LocalDate.of(2026, 6, 1)));

        assertThat(response.id()).isEqualTo(60L);
        assertThat(response.status()).isEqualTo("SUBMITTED");
        assertThat(response.totalMinutes()).isEqualTo(480);
        verify(notificationService).create(
                eq(3L), eq("TIMESHEET_SUBMITTED"), any(), any(), eq("TIMESHEET"), eq(60L));
    }

    @Test
    void companyApprovesTimesheet() {
        Timesheet timesheet = new Timesheet();
        timesheet.setId(60L);
        timesheet.setApplication(application);
        timesheet.setWeekStart(LocalDate.of(2026, 6, 1));
        timesheet.setWeekEnd(LocalDate.of(2026, 6, 7));
        timesheet.setStatus(TimesheetStatus.SUBMITTED);
        timesheet.setSubmittedAt(Instant.parse("2026-06-08T00:00:00Z")
                .atZone(ZoneOffset.UTC).toLocalDateTime());
        when(timesheetRepository.findWithDetailsById(60L)).thenReturn(Optional.of(timesheet));

        var response = service.review(
                3L, 60L, new TimesheetReviewRequest(TimesheetStatus.APPROVED, "Looks good"));

        assertThat(response.status()).isEqualTo("APPROVED");
        assertThat(response.reviewNotes()).isEqualTo("Looks good");
        verify(notificationService).create(
                eq(2L), eq("TIMESHEET_STATUS"), any(), any(), eq("TIMESHEET"), eq(60L));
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

        User companyUser = new User();
        companyUser.setId(3L);
        companyUser.setRole(Role.COMPANY);

        CompanyProfile company = new CompanyProfile();
        company.setId(1L);
        company.setUser(companyUser);
        company.setCompanyName("Acme");

        Internship internship = new Internship();
        ReflectionTestUtils.setField(internship, "id", 20L);
        internship.setCompany(company);
        internship.setPositionTitle("Developer Intern");
        internship.setDepartment("IT");
        internship.setDescription("Description");
        internship.setTotalSlots(1);
        internship.setAcceptedCount(1);
        internship.setStartDate(LocalDate.of(2026, 6, 1));
        internship.setDeadline(LocalDate.of(2026, 5, 20));
        internship.setStatus(com.citu.ojt.internship.domain.InternshipStatus.CLOSED);

        Application application = new Application();
        ReflectionTestUtils.setField(application, "id", 30L);
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(ApplicationStatus.ACCEPTED);
        return application;
    }
}
