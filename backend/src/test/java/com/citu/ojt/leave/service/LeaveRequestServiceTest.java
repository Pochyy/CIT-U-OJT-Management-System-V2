package com.citu.ojt.leave.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.leave.api.LeaveCreateRequest;
import com.citu.ojt.leave.api.LeaveReviewRequest;
import com.citu.ojt.leave.domain.LeaveRequest;
import com.citu.ojt.leave.domain.LeaveStatus;
import com.citu.ojt.leave.domain.LeaveType;
import com.citu.ojt.leave.repository.LeaveRequestRepository;
import com.citu.ojt.notification.service.NotificationService;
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

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LeaveRequestServiceTest {

    @Mock
    private LeaveRequestRepository leaveRepository;
    @Mock
    private OjtAccessService accessService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditService auditService;

    private LeaveRequestService service;
    private Application application;
    private CompanyProfile company;

    @BeforeEach
    void setUp() {
        service = new LeaveRequestService(
                leaveRepository,
                accessService,
                notificationService,
                userRepository,
                auditService,
                Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC)
        );
        application = application();
        company = application.getInternship().getCompany();
        when(accessService.requireAcceptedForStudent(2L)).thenReturn(application);
        when(accessService.requireCompany(3L)).thenReturn(company);
        when(leaveRepository.existsByApplication_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                any(), any(), any(), any())).thenReturn(false);
        when(leaveRepository.save(any(LeaveRequest.class)))
                .thenAnswer(invocation -> {
                    LeaveRequest leave = invocation.getArgument(0);
                    if (leave.getId() == null) {
                        leave.setId(50L);
                    }
                    return leave;
                });
        when(userRepository.getReferenceById(3L)).thenReturn(company.getUser());
    }

    @Test
    void createsPendingLeaveRequest() {
        var response = service.create(2L, new LeaveCreateRequest(
                LocalDate.of(2026, 6, 8),
                LocalDate.of(2026, 6, 9),
                LeaveType.SICK,
                "Fever"
        ));

        assertThat(response.id()).isEqualTo(50L);
        assertThat(response.status()).isEqualTo("PENDING");
        verify(notificationService).create(
                eq(3L), eq("LEAVE_REQUEST"), any(), any(), eq("LEAVE_REQUEST"), eq(50L));
        verify(auditService).record(eq(2L), eq("LEAVE_CREATE"), eq("LEAVE_REQUEST"), eq(50L), any(), any());
    }

    @Test
    void rejectsOverlappingLeave() {
        when(leaveRepository.existsByApplication_IdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                any(), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.create(2L, new LeaveCreateRequest(
                LocalDate.of(2026, 6, 8),
                LocalDate.of(2026, 6, 9),
                LeaveType.VACATION,
                "Trip"
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("LEAVE_OVERLAP"));
    }

    @Test
    void companyApprovesLeave() {
        LeaveRequest leave = new LeaveRequest();
        leave.setId(50L);
        leave.setApplication(application);
        leave.setStartDate(LocalDate.of(2026, 6, 8));
        leave.setEndDate(LocalDate.of(2026, 6, 9));
        leave.setLeaveType(LeaveType.SICK);
        leave.setReason("Fever");
        leave.setStatus(LeaveStatus.PENDING);
        when(leaveRepository.findWithDetailsById(50L)).thenReturn(Optional.of(leave));

        var response = service.reviewForCompany(
                3L, 50L, new LeaveReviewRequest(LeaveStatus.APPROVED, "Get well"));

        assertThat(response.status()).isEqualTo("APPROVED");
        assertThat(response.reviewNotes()).isEqualTo("Get well");
        verify(notificationService).create(
                eq(2L), eq("LEAVE_STATUS"), any(), any(), eq("LEAVE_REQUEST"), eq(50L));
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
