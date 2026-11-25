package com.citu.ojt.auth.service;

import com.citu.ojt.auth.api.LoginRequest;
import com.citu.ojt.auth.domain.RefreshToken;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import com.citu.ojt.common.config.AppProperties;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.security.JwtService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    private static final String SECRET =
            "test-only-secret-that-is-long-enough-for-hs512-signing-and-verification-1234567890";
    private static final Instant FIXED_NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private UserRepository userRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private CompanyProfileRepository companyProfileRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthRateLimiter authRateLimiter;

    private AuthService authService;
    private Clock clock;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties(
                new AppProperties.Jwt(SECRET, Duration.ofMinutes(15), Duration.ofDays(7), "citu-ojt-test"),
                new AppProperties.Cors(List.of("http://localhost:5173")),
                new AppProperties.Cookie(false),
                new AppProperties.Seed(false, null, null, null, null, null, null, null)
        );
        clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        authService = new AuthService(
                userRepository,
                studentProfileRepository,
                companyProfileRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtService,
                properties,
                authRateLimiter,
                clock
        );

        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(studentProfileRepository.findByUser_Id(any())).thenReturn(Optional.empty());
        when(companyProfileRepository.findByUser_Id(any())).thenReturn(Optional.empty());
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-token");
        when(jwtService.accessTtlSeconds()).thenReturn(900L);
    }

    @Test
    void logsInWithEmailAndIssuesRefreshToken() {
        User user = user(1L, "coordinator@citu.edu", Role.COORDINATOR, UserStatus.ACTIVE);
        when(userRepository.findByEmailIgnoreCase("coordinator@citu.edu")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hash")).thenReturn(true);

        AuthResult result = authService.login(
                new LoginRequest("coordinator@citu.edu", "password123"), "JUnit", "127.0.0.1");

        assertThat(result.accessToken()).isEqualTo("access-token");
        assertThat(result.refreshToken()).isNotBlank();
        assertThat(result.expiresIn()).isEqualTo(900);
        assertThat(result.user().role()).isEqualTo("COORDINATOR");

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken saved = captor.getValue();
        assertThat(saved.getTokenHash()).hasSize(64);
        assertThat(saved.getFamilyId()).isNotBlank();
        assertThat(saved.getExpiresAt()).isEqualTo(LocalDateTime.ofInstant(FIXED_NOW.plus(Duration.ofDays(7)), ZoneOffset.UTC));
        assertThat(saved.getRevokedAt()).isNull();
    }

    @Test
    void logsInWithStudentNumber() {
        User user = user(2L, null, Role.STUDENT, UserStatus.ACTIVE);
        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setUser(user);
        student.setStudentNumber("2026-0001");
        when(studentProfileRepository.findByStudentNumber("2026-0001")).thenReturn(Optional.of(student));
        when(studentProfileRepository.findByUser_Id(2L)).thenReturn(Optional.of(student));
        when(passwordEncoder.matches("password123", "hash")).thenReturn(true);

        AuthResult result = authService.login(new LoginRequest("2026-0001", "password123"), null, null);

        assertThat(result.user().studentNumber()).isEqualTo("2026-0001");
        verify(userRepository, never()).findByEmailIgnoreCase(anyString());
    }

    @Test
    void rejectsWrongPassword() {
        User user = user(1L, "coordinator@citu.edu", Role.COORDINATOR, UserStatus.ACTIVE);
        when(userRepository.findByEmailIgnoreCase("coordinator@citu.edu")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("coordinator@citu.edu", "password123"), null, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void rejectsSuspendedAccount() {
        User user = user(1L, "coordinator@citu.edu", Role.COORDINATOR, UserStatus.SUSPENDED);
        when(userRepository.findByEmailIgnoreCase("coordinator@citu.edu")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("coordinator@citu.edu", "password123"), null, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void rotatesValidRefreshToken() {
        User user = user(1L, "coordinator@citu.edu", Role.COORDINATOR, UserStatus.ACTIVE);
        RefreshToken current = refreshToken(user, "family-1", LocalDateTime.ofInstant(FIXED_NOW.plusSeconds(60), ZoneOffset.UTC));
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(current));

        AuthResult result = authService.refresh("raw-refresh", "JUnit", "127.0.0.1");

        assertThat(result.refreshToken()).isNotBlank();
        assertThat(current.getRevokedAt()).isNotNull();

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(captor.getValue().getFamilyId()).isEqualTo("family-1");
    }

    @Test
    void detectsRefreshTokenReuseAndRevokesFamily() {
        User user = user(1L, "coordinator@citu.edu", Role.COORDINATOR, UserStatus.ACTIVE);
        RefreshToken current = refreshToken(user, "family-1", LocalDateTime.ofInstant(FIXED_NOW.plusSeconds(60), ZoneOffset.UTC));
        current.setRevokedAt(LocalDateTime.ofInstant(FIXED_NOW.minusSeconds(10), ZoneOffset.UTC));
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(current));

        assertThatThrownBy(() -> authService.refresh("raw-refresh", null, null))
                .isInstanceOf(ApiException.class);
        verify(refreshTokenRepository).revokeFamily(anyString(), any(LocalDateTime.class));
    }

    @Test
    void rejectsExpiredRefreshToken() {
        User user = user(1L, "coordinator@citu.edu", Role.COORDINATOR, UserStatus.ACTIVE);
        RefreshToken current = refreshToken(user, "family-1", LocalDateTime.ofInstant(FIXED_NOW.minusSeconds(1), ZoneOffset.UTC));
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(current));

        assertThatThrownBy(() -> authService.refresh("raw-refresh", null, null))
                .isInstanceOf(ApiException.class);
        assertThat(current.getRevokedAt()).isNotNull();
    }

    @Test
    void logoutRevokesTokenFamily() {
        User user = user(1L, "coordinator@citu.edu", Role.COORDINATOR, UserStatus.ACTIVE);
        RefreshToken current = refreshToken(user, "family-9", LocalDateTime.ofInstant(FIXED_NOW.plusSeconds(60), ZoneOffset.UTC));
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(current));

        authService.logout("raw-refresh");

        verify(refreshTokenRepository).revokeFamily(anyString(), any(LocalDateTime.class));
    }

    private User user(Long id, String email, Role role, UserStatus status) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(status);
        user.setPasswordHash("hash");
        user.setFirstName("Test");
        user.setLastName("User");
        return user;
    }

    private RefreshToken refreshToken(User user, String familyId, LocalDateTime expiresAt) {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setFamilyId(familyId);
        token.setTokenHash("hashed");
        token.setCreatedAt(LocalDateTime.ofInstant(FIXED_NOW.minusSeconds(60), ZoneOffset.UTC));
        token.setExpiresAt(expiresAt);
        return token;
    }
}
