package com.citu.ojt.application.service;

import com.citu.ojt.application.api.ApplicationCreateRequest;
import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.internship.domain.InternshipStatus;
import com.citu.ojt.internship.repository.InternshipRepository;
import com.citu.ojt.notification.service.NotificationService;
import com.citu.ojt.placement.service.PlacementService;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private InternshipRepository internshipRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private PlacementService placementService;
    @Mock
    private AuditService auditService;

    private ApplicationService applicationService;
    private User studentUser;
    private StudentProfile student;
    private User companyUser;
    private CompanyProfile company;
    private Internship internship;

    @BeforeEach
    void setUp() {
        applicationService = new ApplicationService(
                applicationRepository,
                internshipRepository,
                studentProfileRepository,
                companyProfileRepository,
                userRepository,
                notificationService,
                placementService,
                auditService,
                Clock.fixed(Instant.parse("2026-03-01T00:00:00Z"), ZoneOffset.UTC)
        );

        studentUser = new User();
        studentUser.setId(2L);
        studentUser.setEmail("student@example.com");
        studentUser.setFirstName("Demo");
        studentUser.setLastName("Student");
        studentUser.setRole(Role.STUDENT);
        studentUser.setStatus(UserStatus.ACTIVE);

        student = new StudentProfile();
        student.setId(10L);
        student.setUser(studentUser);
        student.setStudentNumber("2026-0001");
        student.setProgram("BSIT");
        student.setVerificationStatus("VERIFIED");

        companyUser = new User();
        companyUser.setId(3L);
        companyUser.setEmail("company@example.com");
        companyUser.setFirstName("Demo");
        companyUser.setLastName("Company");
        companyUser.setRole(Role.COMPANY);
        companyUser.setStatus(UserStatus.ACTIVE);

        company = new CompanyProfile();
        company.setId(1L);
        company.setUser(companyUser);
        company.setCompanyName("Demo Partner Company");
        company.setVerificationStatus("VERIFIED");

        internship = new Internship();
        ReflectionTestUtils.setField(internship, "id", 20L);
        internship.setCompany(company);
        internship.setPositionTitle("Software Engineering Intern");
        internship.setDepartment("IT");
        internship.setDescription("Description");
        internship.setRequiredSkills(List.of("Java"));
        internship.setTotalSlots(1);
        internship.setAcceptedCount(0);
        internship.setRequiredHours(BigDecimal.valueOf(486));
        internship.setWorkSetup("Hybrid");
        internship.setStartDate(LocalDate.of(2026, 4, 1));
        internship.setDeadline(LocalDate.of(2026, 3, 20));
        internship.setStatus(InternshipStatus.OPEN);

        when(studentProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(student));
        when(studentProfileRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(student));
        when(companyProfileRepository.findByUser_Id(3L)).thenReturn(Optional.of(company));
        when(internshipRepository.findById(20L)).thenReturn(Optional.of(internship));
        when(internshipRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(internship));
        when(internshipRepository.save(any(Internship.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(applicationRepository.existsByStudent_IdAndInternship_Id(10L, 20L)).thenReturn(false);
        when(applicationRepository.existsByStudent_IdAndStatus(10L, ApplicationStatus.ACCEPTED))
                .thenReturn(false);
        when(userRepository.getReferenceById(3L)).thenReturn(companyUser);
    }

    @Test
    void studentAppliesToOpenInternship() {
        var response = applicationService.apply(2L, new ApplicationCreateRequest(20L, "I am interested."));

        assertThat(response.status()).isEqualTo("SUBMITTED");
        assertThat(response.positionTitle()).isEqualTo("Software Engineering Intern");
        assertThat(response.companyName()).isEqualTo("Demo Partner Company");
        verify(notificationService).create(
                eq(3L), eq("NEW_APPLICANT"), any(), any(), eq("APPLICATION"), any());
        verify(auditService).record(eq(2L), eq("APPLICATION_SUBMIT"), eq("APPLICATION"), any(), any(), anyMap());
    }

    @Test
    void blocksUnverifiedStudentFromApplying() {
        student.setVerificationStatus("PENDING");

        assertThatThrownBy(() -> applicationService.apply(2L, new ApplicationCreateRequest(20L, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("STUDENT_NOT_VERIFIED"));
    }

    @Test
    void blocksDuplicateApplication() {
        when(applicationRepository.existsByStudent_IdAndInternship_Id(10L, 20L)).thenReturn(true);

        assertThatThrownBy(() -> applicationService.apply(2L, new ApplicationCreateRequest(20L, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("ALREADY_APPLIED"));
    }

    @Test
    void shortlistsApplication() {
        Application application = application(ApplicationStatus.SUBMITTED);
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));

        var response = applicationService.decide(3L, 30L, ApplicationStatus.SHORTLISTED, "Good profile");

        assertThat(response.status()).isEqualTo("SHORTLISTED");
        verify(notificationService).create(
                eq(2L), eq("APPLICATION_STATUS"), any(), any(), eq("APPLICATION"), any());
    }

    @Test
    void acceptsApplicationAndConsumesSlot() {
        Application application = application(ApplicationStatus.SHORTLISTED);
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));

        var response = applicationService.decide(3L, 30L, ApplicationStatus.ACCEPTED, "Welcome");

        assertThat(response.status()).isEqualTo("ACCEPTED");
        assertThat(internship.getAcceptedCount()).isEqualTo(1);
        verify(placementService).ensureForAcceptedApplication(any(Application.class), eq(3L));
    }

    @Test
    void blocksAcceptanceWhenMoaExpired() {
        company.setMoaValidUntil(LocalDate.of(2026, 2, 1));
        Application application = application(ApplicationStatus.SHORTLISTED);
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));

        assertThatThrownBy(() -> applicationService.decide(3L, 30L, ApplicationStatus.ACCEPTED, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("COMPANY_MOA_EXPIRED"));
    }

    @Test
    void blocksAcceptanceWhenCapacityIsFull() {
        internship.setAcceptedCount(1);
        Application application = application(ApplicationStatus.SHORTLISTED);
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));

        assertThatThrownBy(() -> applicationService.decide(3L, 30L, ApplicationStatus.ACCEPTED, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("INTERNSHIP_FULL"));
    }

    @Test
    void blocksStudentWithAnotherAcceptedInternship() {
        Application application = application(ApplicationStatus.SHORTLISTED);
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));
        when(applicationRepository.existsByStudent_IdAndStatus(10L, ApplicationStatus.ACCEPTED))
                .thenReturn(true);

        assertThatThrownBy(() -> applicationService.decide(3L, 30L, ApplicationStatus.ACCEPTED, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("STUDENT_ALREADY_ACCEPTED"));
    }

    @Test
    void blocksSkippingTheShortlistStage() {
        Application application = application(ApplicationStatus.SUBMITTED);
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));

        assertThatThrownBy(() -> applicationService.decide(3L, 30L, ApplicationStatus.ACCEPTED, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("INVALID_APPLICATION_TRANSITION"));
        verify(internshipRepository, never()).save(any());
    }

    @Test
    void withdrawsSubmittedApplication() {
        Application application = application(ApplicationStatus.SUBMITTED);
        when(applicationRepository.findById(30L)).thenReturn(Optional.of(application));

        var response = applicationService.withdraw(2L, 30L);

        assertThat(response.status()).isEqualTo("WITHDRAWN");
        verify(notificationService).create(
                eq(3L), eq("APPLICATION_WITHDRAWN"), any(), any(), eq("APPLICATION"), any());
    }

    private Application application(ApplicationStatus status) {
        Application application = new Application();
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(status);
        application.setAppliedAt(LocalDateTime.of(2026, 3, 1, 0, 0));
        return application;
    }
}
