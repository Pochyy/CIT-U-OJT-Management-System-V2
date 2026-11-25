package com.citu.ojt.profile.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.service.AccountRecoveryService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.coordinator.domain.CoordinatorProfile;
import com.citu.ojt.coordinator.repository.CoordinatorProfileRepository;
import com.citu.ojt.profile.api.ProfileResponse;
import com.citu.ojt.profile.api.ProfileUpdateRequest;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProfileServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private CoordinatorProfileRepository coordinatorProfileRepository;
    @Mock
    private AccountRecoveryService accountRecoveryService;
    @Mock
    private AuditService auditService;

    private ProfileService profileService;

    @BeforeEach
    void setUp() {
        profileService = new ProfileService(
                userRepository,
                studentProfileRepository,
                companyProfileRepository,
                coordinatorProfileRepository,
                accountRecoveryService,
                auditService
        );
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(studentProfileRepository.save(any(StudentProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(companyProfileRepository.save(any(CompanyProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(coordinatorProfileRepository.save(any(CoordinatorProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void returnsStudentProfile() {
        User user = user(1L, Role.STUDENT, null);
        StudentProfile student = student(user);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(studentProfileRepository.findByUser_Id(1L)).thenReturn(Optional.of(student));
        when(companyProfileRepository.findByUser_Id(1L)).thenReturn(Optional.empty());
        when(coordinatorProfileRepository.findByUser_Id(1L)).thenReturn(Optional.empty());

        ProfileResponse response = profileService.get(1L);

        assertThat(response.role()).isEqualTo("STUDENT");
        assertThat(response.student().studentNumber()).isEqualTo("2026-0001");
        assertThat(response.emailVerified()).isFalse();
    }

    @Test
    void updatesStudentProfileAndAddsEmail() {
        User user = user(1L, Role.STUDENT, null);
        StudentProfile student = student(user);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(studentProfileRepository.findByUser_Id(1L)).thenReturn(Optional.of(student));
        when(companyProfileRepository.findByUser_Id(1L)).thenReturn(Optional.empty());
        when(coordinatorProfileRepository.findByUser_Id(1L)).thenReturn(Optional.empty());
        when(userRepository.existsByEmailIgnoreCase("new.student@citu.edu")).thenReturn(false);

        ProfileResponse response = profileService.update(1L, request(
                "Maria", "Santos", "NEW.STUDENT@citu.edu", "BS Computer Science", 3,
                "College of Computer Studies", "+63 917 111 1111",
                null, null, null, null, null, null));

        assertThat(response.firstName()).isEqualTo("Maria");
        assertThat(response.student().program()).isEqualTo("BS Computer Science");
        assertThat(response.student().yearLevel()).isEqualTo(3);
        assertThat(user.getEmail()).isEqualTo("new.student@citu.edu");
        assertThat(user.getEmailVerifiedAt()).isNull();
        verify(accountRecoveryService).sendVerification(user);
        verify(auditService).record(eq(1L), eq("PROFILE_UPDATE"), eq("USER"), eq(1L), any(), any());
    }

    @Test
    void rejectsEmailAlreadyRegisteredForStudent() {
        User user = user(1L, Role.STUDENT, null);
        StudentProfile student = student(user);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(studentProfileRepository.findByUser_Id(1L)).thenReturn(Optional.of(student));
        when(companyProfileRepository.findByUser_Id(1L)).thenReturn(Optional.empty());
        when(coordinatorProfileRepository.findByUser_Id(1L)).thenReturn(Optional.empty());
        when(userRepository.existsByEmailIgnoreCase("taken@citu.edu")).thenReturn(true);

        assertThatThrownBy(() -> profileService.update(1L, request(
                "Maria", "Santos", "taken@citu.edu", null, null,
                null, null, null, null, null, null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("ALREADY_EXISTS"));
    }

    @Test
    void updatesCompanyProfile() {
        User user = user(2L, Role.COMPANY, "hr@acme.com");
        CompanyProfile company = new CompanyProfile();
        company.setId(9L);
        company.setUser(user);
        company.setCompanyName("Acme");
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(studentProfileRepository.findByUser_Id(2L)).thenReturn(Optional.empty());
        when(companyProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(company));
        when(coordinatorProfileRepository.findByUser_Id(2L)).thenReturn(Optional.empty());

        ProfileResponse response = profileService.update(2L, request(
                "Ana", "Cruz", null, null, null, null, "+63 32 111 1111",
                "Acme Philippines", "IT Services", "200-500", "https://acme.example",
                "Cebu IT Park", "We build software."));

        assertThat(response.company().companyName()).isEqualTo("Acme Philippines");
        assertThat(response.company().industry()).isEqualTo("IT Services");
        assertThat(response.company().about()).isEqualTo("We build software.");
    }

    @Test
    void rejectsBlankCompanyName() {
        User user = user(2L, Role.COMPANY, "hr@acme.com");
        CompanyProfile company = new CompanyProfile();
        company.setUser(user);
        company.setCompanyName("Acme");
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(studentProfileRepository.findByUser_Id(2L)).thenReturn(Optional.empty());
        when(companyProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(company));
        when(coordinatorProfileRepository.findByUser_Id(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.update(2L, request(
                "Ana", "Cruz", null, null, null, null, null,
                " ", null, null, null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("COMPANY_NAME_REQUIRED"));
    }

    @Test
    void updatesCoordinatorProfile() {
        User user = user(3L, Role.COORDINATOR, "coordinator@citu.edu");
        CoordinatorProfile coordinator = new CoordinatorProfile();
        coordinator.setId(4L);
        coordinator.setUser(user);
        coordinator.setEmployeeNumber("COORD-1");
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(studentProfileRepository.findByUser_Id(3L)).thenReturn(Optional.empty());
        when(companyProfileRepository.findByUser_Id(3L)).thenReturn(Optional.empty());
        when(coordinatorProfileRepository.findByUser_Id(3L)).thenReturn(Optional.of(coordinator));

        ProfileResponse response = profileService.update(3L, request(
                "OJT", "Lead", null, "BSIT", null, "College of Computer Studies",
                null, null, null, null, null, null, null));

        assertThat(response.firstName()).isEqualTo("OJT");
        assertThat(response.coordinator().department()).isEqualTo("College of Computer Studies");
        assertThat(response.coordinator().program()).isEqualTo("BSIT");
    }

    private User user(Long id, Role role, String email) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        user.setEmail(email);
        user.setFirstName("Old");
        user.setLastName("Name");
        return user;
    }

    private StudentProfile student(User user) {
        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setUser(user);
        student.setStudentNumber("2026-0001");
        student.setProgram("BSIT");
        student.setYearLevel(4);
        student.setDepartment("CCS");
        student.setVerificationStatus("PENDING");
        return student;
    }

    private ProfileUpdateRequest request(
            String firstName,
            String lastName,
            String email,
            String program,
            Integer yearLevel,
            String department,
            String phone,
            String companyName,
            String industry,
            String companySize,
            String website,
            String address,
            String about
    ) {
        return new ProfileUpdateRequest(
                firstName, lastName, email, program, yearLevel, department, phone,
                companyName, industry, companySize, website, address, about);
    }
}
