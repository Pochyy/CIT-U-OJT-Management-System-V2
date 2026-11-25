package com.citu.ojt.auth.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.domain.AccountToken;
import com.citu.ojt.auth.domain.AccountTokenPurpose;
import com.citu.ojt.auth.repository.AccountTokenRepository;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.security.Tokens;
import com.citu.ojt.notification.service.EmailService;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccountRecoveryServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-03-01T00:00:00Z");

    @Mock
    private UserRepository userRepository;
    @Mock
    private AccountTokenRepository accountTokenRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private EmailService emailService;
    @Mock
    private AuditService auditService;
    @Mock
    private AuthRateLimiter authRateLimiter;

    private AccountRecoveryService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        service = new AccountRecoveryService(
                userRepository,
                accountTokenRepository,
                refreshTokenRepository,
                passwordEncoder,
                new PasswordPolicy(),
                emailService,
                auditService,
                authRateLimiter,
                clock,
                "http://localhost:5174/"
        );

        when(accountTokenRepository.save(any(AccountToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode(any())).thenReturn("new-hash");
    }

    @Test
    void issuesVerificationTokenAndSendsLink() {
        User user = user(1L, "student@citu.edu");

        service.sendVerification(user);

        ArgumentCaptor<AccountToken> captor = ArgumentCaptor.forClass(AccountToken.class);
        verify(accountTokenRepository).save(captor.capture());
        AccountToken token = captor.getValue();
        assertThat(token.getPurpose()).isEqualTo(AccountTokenPurpose.EMAIL_VERIFICATION);
        assertThat(token.getTokenHash()).hasSize(64);
        assertThat(token.getExpiresAt()).isEqualTo(LocalDateTime.ofInstant(FIXED_NOW.plus(Duration.ofHours(24)), ZoneOffset.UTC));
        verify(accountTokenRepository).invalidateOutstanding(eq(1L), eq(AccountTokenPurpose.EMAIL_VERIFICATION), any());
        verify(emailService).send(eq("student@citu.edu"), contains("Verify"), contains("/verify-email?token="));
    }

    @Test
    void doesNotSendVerificationWhenEmailIsAlreadyVerified() {
        User user = user(1L, "student@citu.edu");
        user.setEmailVerifiedAt(LocalDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC));

        service.sendVerification(user);

        verify(accountTokenRepository, never()).save(any());
        verify(emailService, never()).send(any(), any(), any());
    }

    @Test
    void forgotPasswordSendsResetLinkOnlyForKnownEmail() {
        User user = user(1L, "student@citu.edu");
        when(userRepository.findByEmailIgnoreCase("student@citu.edu")).thenReturn(Optional.of(user));

        service.requestPasswordReset(" Student@CITU.edu ", "127.0.0.1");

        ArgumentCaptor<AccountToken> captor = ArgumentCaptor.forClass(AccountToken.class);
        verify(accountTokenRepository).save(captor.capture());
        assertThat(captor.getValue().getPurpose()).isEqualTo(AccountTokenPurpose.PASSWORD_RESET);
        verify(emailService).send(eq("student@citu.edu"), contains("Reset"), contains("/reset-password?token="));

        service.requestPasswordReset("missing@citu.edu", "127.0.0.1");
        verify(emailService, never()).send(eq("missing@citu.edu"), any(), any());
    }

    @Test
    void verifiesEmailAndConsumesToken() {
        User user = user(1L, "student@citu.edu");
        AccountToken token = token(user, AccountTokenPurpose.EMAIL_VERIFICATION, "verify-token", FIXED_NOW.plus(Duration.ofHours(1)));
        when(accountTokenRepository.findByTokenHash(Tokens.sha256("verify-token"))).thenReturn(Optional.of(token));

        service.verifyEmail("verify-token", "127.0.0.1");

        assertThat(user.getEmailVerifiedAt()).isEqualTo(LocalDateTime.ofInstant(FIXED_NOW, ZoneOffset.UTC));
        assertThat(token.getUsedAt()).isNotNull();
        verify(userRepository).save(user);
        verify(auditService).record(eq(1L), eq("EMAIL_VERIFIED"), eq("USER"), eq(1L), any(), any());

        assertThatThrownBy(() -> service.verifyEmail("verify-token", "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("INVALID_VERIFICATION_TOKEN"));
    }

    @Test
    void rejectsExpiredVerificationToken() {
        User user = user(1L, "student@citu.edu");
        AccountToken token = token(user, AccountTokenPurpose.EMAIL_VERIFICATION, "verify-token", FIXED_NOW.minusSeconds(1));
        when(accountTokenRepository.findByTokenHash(Tokens.sha256("verify-token"))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.verifyEmail("verify-token", "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("INVALID_VERIFICATION_TOKEN"));
    }

    @Test
    void resetsPasswordRevokesSessionsAndRejectsReuse() {
        User user = user(1L, "student@citu.edu");
        AccountToken token = token(user, AccountTokenPurpose.PASSWORD_RESET, "reset-token", FIXED_NOW.plus(Duration.ofMinutes(30)));
        when(accountTokenRepository.findByTokenHash(Tokens.sha256("reset-token"))).thenReturn(Optional.of(token));

        service.resetPassword("reset-token", "Password123!", "127.0.0.1");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        assertThat(token.getUsedAt()).isNotNull();
        verify(userRepository).save(user);
        verify(refreshTokenRepository).revokeAllForUser(eq(1L), any());
        verify(auditService).record(eq(1L), eq("PASSWORD_RESET"), eq("USER"), eq(1L), any(), any());

        assertThatThrownBy(() -> service.resetPassword("reset-token", "Password123!", "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("INVALID_RESET_TOKEN"));
    }

    @Test
    void rejectsWeakPasswordBeforeConsumingResetToken() {
        User user = user(1L, "student@citu.edu");
        AccountToken token = token(user, AccountTokenPurpose.PASSWORD_RESET, "reset-token", FIXED_NOW.plus(Duration.ofMinutes(30)));
        when(accountTokenRepository.findByTokenHash(Tokens.sha256("reset-token"))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.resetPassword("reset-token", "weak", "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("WEAK_PASSWORD"));

        assertThat(token.getUsedAt()).isNull();
    }

    @Test
    void changesPasswordWhenCurrentPasswordMatches() {
        User user = user(1L, "student@citu.edu");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassword123!", "hash")).thenReturn(true);

        service.changePassword(1L, "OldPassword123!", "NewPassword123!");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(refreshTokenRepository).revokeAllForUser(eq(1L), any());
        verify(auditService).record(eq(1L), eq("PASSWORD_CHANGE"), eq("USER"), eq(1L), any(), any());
    }

    @Test
    void rejectsIncorrectCurrentPassword() {
        User user = user(1L, "student@citu.edu");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword123!", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(1L, "WrongPassword123!", "NewPassword123!"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("CURRENT_PASSWORD_INVALID"));
    }

    private User user(Long id, String email) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setPasswordHash("hash");
        user.setRole(Role.STUDENT);
        return user;
    }

    private AccountToken token(User user, AccountTokenPurpose purpose, String rawToken, Instant expiresAt) {
        AccountToken token = new AccountToken();
        token.setUser(user);
        token.setPurpose(purpose);
        token.setTokenHash(Tokens.sha256(rawToken));
        token.setExpiresAt(LocalDateTime.ofInstant(expiresAt, ZoneOffset.UTC));
        return token;
    }
}
