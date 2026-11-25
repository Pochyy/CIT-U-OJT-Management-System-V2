package com.citu.ojt.auth.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.api.SessionResponse;
import com.citu.ojt.auth.domain.RefreshToken;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.security.Tokens;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SessionService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditService auditService;
    private final Clock clock;

    public SessionService(RefreshTokenRepository refreshTokenRepository, AuditService auditService, Clock clock) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> list(Long userId, String rawRefreshToken) {
        LocalDateTime now = LocalDateTime.now(clock);
        String currentFamily = currentFamily(userId, rawRefreshToken);
        List<RefreshToken> tokens = refreshTokenRepository
                .findByUser_IdAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(userId, now);

        Map<String, List<RefreshToken>> byFamily = new LinkedHashMap<>();
        for (RefreshToken token : tokens) {
            byFamily.computeIfAbsent(token.getFamilyId(), ignored -> new ArrayList<>()).add(token);
        }

        return byFamily.entrySet().stream()
                .map(entry -> {
                    List<RefreshToken> familyTokens = entry.getValue();
                    RefreshToken latest = familyTokens.get(0);
                    LocalDateTime startedAt = familyTokens.stream()
                            .map(RefreshToken::getCreatedAt)
                            .min(Comparator.naturalOrder())
                            .orElse(latest.getCreatedAt());
                    return new SessionResponse(
                            entry.getKey(),
                            entry.getKey().equals(currentFamily),
                            latest.getUserAgent(),
                            latest.getIpAddress(),
                            startedAt,
                            latest.getCreatedAt(),
                            latest.getExpiresAt()
                    );
                })
                .sorted(Comparator.comparing(SessionResponse::lastUsedAt).reversed())
                .toList();
    }

    @Transactional
    public boolean revoke(Long userId, String familyId) {
        List<RefreshToken> tokens = refreshTokenRepository.findByFamilyId(familyId);
        if (tokens.isEmpty() || tokens.stream().anyMatch(token -> !token.getUser().getId().equals(userId))) {
            throw new ApiException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Session not found.");
        }

        refreshTokenRepository.revokeFamily(familyId, LocalDateTime.now(clock));
        auditService.record(userId, "SESSION_REVOKE", "REFRESH_SESSION", null, null,
                Map.of("familyId", familyId));
        return true;
    }

    @Transactional
    public int revokeOthers(Long userId, String rawRefreshToken) {
        String familyId = currentFamily(userId, rawRefreshToken);
        if (familyId == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "SESSION_REQUIRED",
                    "Your current session could not be identified."
            );
        }

        int revoked = refreshTokenRepository.revokeOtherFamilies(
                userId, familyId, LocalDateTime.now(clock));
        auditService.record(userId, "SESSION_REVOKE_OTHERS", "REFRESH_SESSION", null, null,
                Map.of("familyId", familyId, "revoked", revoked));
        return revoked;
    }

    @Transactional
    public int revokeAll(Long userId) {
        int revoked = refreshTokenRepository.revokeAllForUser(userId, LocalDateTime.now(clock));
        auditService.record(userId, "SESSION_REVOKE_ALL", "REFRESH_SESSION", null, null,
                Map.of("revoked", revoked));
        return revoked;
    }

    private String currentFamily(Long userId, String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return null;
        }
        return refreshTokenRepository.findByTokenHash(Tokens.sha256(rawRefreshToken.trim()))
                .filter(token -> token.getUser().getId().equals(userId))
                .map(RefreshToken::getFamilyId)
                .orElse(null);
    }
}
