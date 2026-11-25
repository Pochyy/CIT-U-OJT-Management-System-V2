package com.citu.ojt.auth.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.api.RegisterCompanyRequest;
import com.citu.ojt.auth.api.RegisterCoordinatorRequest;
import com.citu.ojt.auth.api.RegisterStudentRequest;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.security.Tokens;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.coordinator.domain.CoordinatorInvite;
import com.citu.ojt.coordinator.domain.CoordinatorProfile;
import com.citu.ojt.coordinator.repository.CoordinatorInviteRepository;
import com.citu.ojt.coordinator.repository.CoordinatorProfileRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RegistrationServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private CoordinatorProfileRepository coordinatorProfileRepository;
    @Mock
    private CoordinatorInviteRepository coordinatorInviteRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private PasswordPolicy passwordPolicy;
    @Mock
    private AccountRecoveryService accountRecoveryService;
    @Mock
    private AuditService auditService;

    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        registrationService = new RegistrationService(
                userRepository,
                studentProfileRepository,
                companyProfileRepository,
                coordinatorProfileRepository,
                coordinatorInviteRepository,
                passwordEncoder,
                passwordPolicy,
                accountRecoveryService,
                auditService,
                Clock.fixed(Instant.parse("2026-02-01T00:00:00Z"), ZoneOffset.UTC)
        );

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(5L);
            return user;
        });
        when(studentProfileRepository.save(any(StudentProfile.class))).thenAnswer(invocation -> {
            StudentProfile profile = invocation.getArgument(0);
            profile.setId(10L);
            return profile;
        });
        when(companyProfileRepository.save(any(CompanyProfile.class))).thenAnswer(invocation -> {
            CompanyProfile profile = invocation.getArgument(0);
            profile.setId(7L);
            return profile;
        });
        when(coordinatorProfileRepository.save(any(CoordinatorProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode(any())).thenReturn("bcrypt-hash");
    }

    @Test
    void registersStudent() {
        when(studentProfileRepository.existsByStudentNumber("2026-9999")).thenReturn(false);

        var summary = registrationService.registerStudent(new RegisterStudentRequest(
                " 2026-9999 ", "student9999@citu.edu", "Demo", "Student",
                "Password123!", "Password123!", "BSIT", 4, "CCS", "+63 900 000 0000"));

        assertThat(summary.role()).isEqualTo("STUDENT");
        assertThat(summary.studentNumber()).isEqualTo("2026-9999");
        assertThat(summary.email()).isEqualTo("student9999@citu.edu");
        assertThat(summary.emailVerified()).isFalse();
        assertThat(summary.status()).isEqualTo("PENDING_VERIFICATION");
        verify(accountRecoveryService).sendVerification(any(User.class));
    }

    @Test
    void rejectsDuplicateStudentEmail() {
        when(userRepository.existsByEmailIgnoreCase("student9999@citu.edu")).thenReturn(true);

        assertThatThrownBy(() -> registrationService.registerStudent(new RegisterStudentRequest(
                "2026-9999", "student9999@citu.edu", "Demo", "Student",
                "Password123!", "Password123!", null, null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void rejectsDuplicateStudentNumber() {
        when(studentProfileRepository.existsByStudentNumber("2026-9999")).thenReturn(true);

        assertThatThrownBy(() -> registrationService.registerStudent(new RegisterStudentRequest(
                "2026-9999", null, "Demo", "Student", "Password123!", "Password123!",
                null, null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void rejectsPasswordMismatch() {
        assertThatThrownBy(() -> registrationService.registerStudent(new RegisterStudentRequest(
                "2026-9999", null, "Demo", "Student", "Password123!", "different123",
                null, null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("PASSWORD_MISMATCH"));
    }

    @Test
    void registersCompany() {
        when(userRepository.existsByEmailIgnoreCase("hr@acme.com")).thenReturn(false);

        var summary = registrationService.registerCompany(new RegisterCompanyRequest(
                "Acme Philippines", "HR@Acme.com", "Ana", "Cruz",
                "Password123!", "Password123!", "+63 32 000 0000", "Cebu City"));

        assertThat(summary.role()).isEqualTo("COMPANY");
        assertThat(summary.companyId()).isEqualTo(7L);
        assertThat(summary.email()).isEqualTo("hr@acme.com");
        assertThat(summary.status()).isEqualTo("PENDING_VERIFICATION");
        verify(accountRecoveryService).sendVerification(any(User.class));
    }

    @Test
    void registersCoordinatorFromInvite() {
        CoordinatorInvite invite = new CoordinatorInvite();
        invite.setEmail("new.coordinator@citu.edu");
        invite.setTokenHash(Tokens.sha256("invite-token"));
        invite.setExpiresAt(LocalDateTime.of(2026, 2, 5, 0, 0));

        when(coordinatorInviteRepository.findByTokenHash(Tokens.sha256("invite-token")))
                .thenReturn(Optional.of(invite));
        when(userRepository.existsByEmailIgnoreCase("new.coordinator@citu.edu")).thenReturn(false);

        var summary = registrationService.registerCoordinator(new RegisterCoordinatorRequest(
                "invite-token", "New", "Coordinator", "Password123!", "Password123!",
                "CCS", "BSIT", "COORD-2"));

        assertThat(summary.role()).isEqualTo("COORDINATOR");
        assertThat(summary.status()).isEqualTo("ACTIVE");
        assertThat(summary.emailVerified()).isTrue();
        assertThat(invite.getUsedAt()).isNotNull();
        assertThat(invite.getUsedBy()).isNotNull();
    }

    @Test
    void rejectsExpiredInvite() {
        CoordinatorInvite invite = new CoordinatorInvite();
        invite.setEmail("new.coordinator@citu.edu");
        invite.setTokenHash(Tokens.sha256("invite-token"));
        invite.setExpiresAt(LocalDateTime.of(2026, 1, 1, 0, 0));

        when(coordinatorInviteRepository.findByTokenHash(Tokens.sha256("invite-token")))
                .thenReturn(Optional.of(invite));

        assertThatThrownBy(() -> registrationService.registerCoordinator(new RegisterCoordinatorRequest(
                "invite-token", "New", "Coordinator", "Password123!", "Password123!",
                null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.GONE));
    }

    @Test
    void validatesUsableInvite() {
        CoordinatorInvite invite = new CoordinatorInvite();
        invite.setEmail("new.coordinator@citu.edu");
        invite.setTokenHash(Tokens.sha256("invite-token"));
        invite.setExpiresAt(LocalDateTime.of(2026, 2, 5, 0, 0));

        when(coordinatorInviteRepository.findByTokenHash(Tokens.sha256("invite-token")))
                .thenReturn(Optional.of(invite));

        var details = registrationService.validateInvite("invite-token");

        assertThat(details.email()).isEqualTo("new.coordinator@citu.edu");
    }
}
