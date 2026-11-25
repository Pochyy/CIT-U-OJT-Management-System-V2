package com.citu.ojt.auth.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.api.SessionResponse;
import com.citu.ojt.auth.domain.RefreshToken;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.security.Tokens;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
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
class SessionServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-04-01T00:00:00Z");

    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private AuditService auditService;

    private SessionService sessionService;

    @BeforeEach
    void setUp() {
        sessionService = new SessionService(
                refreshTokenRepository,
                auditService,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void listsFamiliesMarksCurrentAndSortsByLastUse() {
        User user = user(1L);
        RefreshToken current = token(user, "family-a", "current-raw", FIXED_NOW.minusSeconds(3600));
        RefreshToken a2 = token(user, "family-a", "a2", FIXED_NOW.minusSeconds(60));
        RefreshToken b1 = token(user, "family-b", "b1", FIXED_NOW.minusSeconds(600));

        when(refreshTokenRepository.findByTokenHash(Tokens.sha256("current-raw")))
                .thenReturn(Optional.of(current));
        when(refreshTokenRepository.findByUser_IdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(
                eq(1L), any()))
                .thenReturn(List.of(a2, b1, current));

        List<SessionResponse> sessions = sessionService.list(1L, "current-raw");

        assertThat(sessions).hasSize(2);
        assertThat(sessions.get(0).familyId()).isEqualTo("family-a");
        assertThat(sessions.get(0).current()).isTrue();
        assertThat(sessions.get(0).startedAt()).isEqualTo(current.getCreatedAt());
        assertThat(sessions.get(0).lastUsedAt()).isEqualTo(a2.getCreatedAt());
        assertThat(sessions.get(1).familyId()).isEqualTo("family-b");
        assertThat(sessions.get(1).current()).isFalse();
    }

    @Test
    void revokesOwnedFamily() {
        User user = user(1L);
        RefreshToken token = token(user, "family-a", "raw", FIXED_NOW.minusSeconds(60));
        when(refreshTokenRepository.findByFamilyId("family-a")).thenReturn(List.of(token));

        boolean revoked = sessionService.revoke(1L, "family-a");

        assertThat(revoked).isTrue();
        verify(refreshTokenRepository).revokeFamily(eq("family-a"), any());
        verify(auditService).record(eq(1L), eq("SESSION_REVOKE"), eq("REFRESH_SESSION"), any(), any(), any());
    }

    @Test
    void refusesToRevokeAnotherUsersFamily() {
        User other = user(2L);
        RefreshToken token = token(other, "family-a", "raw", FIXED_NOW.minusSeconds(60));
        when(refreshTokenRepository.findByFamilyId("family-a")).thenReturn(List.of(token));

        assertThatThrownBy(() -> sessionService.revoke(1L, "family-a"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("SESSION_NOT_FOUND"));
    }

    @Test
    void revokesOtherSessions() {
        User user = user(1L);
        RefreshToken current = token(user, "family-a", "current-raw", FIXED_NOW.minusSeconds(60));
        when(refreshTokenRepository.findByTokenHash(Tokens.sha256("current-raw")))
                .thenReturn(Optional.of(current));
        when(refreshTokenRepository.revokeOtherFamilies(eq(1L), eq("family-a"), any())).thenReturn(2);

        int revoked = sessionService.revokeOthers(1L, "current-raw");

        assertThat(revoked).isEqualTo(2);
        verify(refreshTokenRepository).revokeOtherFamilies(eq(1L), eq("family-a"), any());
    }

    @Test
    void revokeOthersRequiresCurrentSession() {
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.revokeOthers(1L, "missing"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("SESSION_REQUIRED"));
    }

    @Test
    void revokesAllSessions() {
        when(refreshTokenRepository.revokeAllForUser(eq(1L), any())).thenReturn(3);

        int revoked = sessionService.revokeAll(1L);

        assertThat(revoked).isEqualTo(3);
        verify(auditService).record(eq(1L), eq("SESSION_REVOKE_ALL"), eq("REFRESH_SESSION"), any(), any(), any());
    }

    private User user(Long id) {
        User user = new User();
        user.setId(id);
        user.setRole(Role.STUDENT);
        return user;
    }

    private RefreshToken token(User user, String familyId, String rawToken, Instant createdAt) {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setFamilyId(familyId);
        token.setTokenHash(Tokens.sha256(rawToken));
        token.setCreatedAt(LocalDateTime.ofInstant(createdAt, ZoneOffset.UTC));
        token.setExpiresAt(LocalDateTime.ofInstant(FIXED_NOW.plusSeconds(86400), ZoneOffset.UTC));
        token.setUserAgent("JUnit");
        token.setIpAddress("127.0.0.1");
        return token;
    }
}
