package com.citu.ojt.auth.service;

import com.citu.ojt.auth.api.LoginRequest;
import com.citu.ojt.auth.api.UserSummary;
import com.citu.ojt.auth.domain.RefreshToken;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import com.citu.ojt.common.config.AppProperties;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.security.JwtService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int REFRESH_TOKEN_BYTES = 32;

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final Clock clock;

    public AuthService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AppProperties properties,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public AuthResult login(LoginRequest request, String userAgent, String ipAddress) {
        User user = resolveUser(request.login());

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        assertAccountUsable(user);
        return issueTokens(user, UUID.randomUUID().toString(), userAgent, ipAddress);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResult refresh(String rawRefreshToken, String userAgent, String ipAddress) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw invalidRefreshToken();
        }

        LocalDateTime now = LocalDateTime.now(clock);
        RefreshToken current = refreshTokenRepository.findByTokenHash(hash(rawRefreshToken))
                .orElseThrow(this::invalidRefreshToken);

        if (current.getRevokedAt() != null) {
            // Token reuse: revoke the whole family.
            refreshTokenRepository.revokeFamily(current.getFamilyId(), now);
            throw invalidRefreshToken();
        }

        if (!current.getExpiresAt().isAfter(now)) {
            current.setRevokedAt(now);
            throw invalidRefreshToken();
        }

        User user = current.getUser();
        assertAccountUsable(user);

        current.setRevokedAt(now);
        return issueTokens(user, current.getFamilyId(), userAgent, ipAddress);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }

        refreshTokenRepository.findByTokenHash(hash(rawRefreshToken))
                .ifPresent(token -> refreshTokenRepository.revokeFamily(
                        token.getFamilyId(), LocalDateTime.now(clock)));
    }

    @Transactional(readOnly = true)
    public UserSummary me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Account no longer exists."));
        return summary(user);
    }

    private User resolveUser(String identifier) {
        String value = identifier.trim();

        if (value.contains("@")) {
            return userRepository.findByEmailIgnoreCase(value)
                    .orElseThrow(this::invalidCredentials);
        }

        StudentProfile student = studentProfileRepository.findByStudentNumber(value)
                .orElseThrow(this::invalidCredentials);
        return student.getUser();
    }

    private void assertAccountUsable(User user) {
        if (user.getStatus() == UserStatus.SUSPENDED
                || user.getStatus() == UserStatus.INACTIVE
                || user.getStatus() == UserStatus.REJECTED) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "ACCOUNT_UNAVAILABLE",
                    "This account is " + user.getStatus().name().toLowerCase().replace('_', ' ') + "."
            );
        }
    }

    private AuthResult issueTokens(User user, String familyId, String userAgent, String ipAddress) {
        LocalDateTime now = LocalDateTime.now(clock);
        String rawRefreshToken = newRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hash(rawRefreshToken));
        refreshToken.setFamilyId(familyId);
        refreshToken.setCreatedAt(now);
        refreshToken.setExpiresAt(now.plus(properties.jwt().refreshTtl()));
        refreshToken.setUserAgent(truncate(userAgent, 255));
        refreshToken.setIpAddress(truncate(ipAddress, 45));
        refreshTokenRepository.save(refreshToken);

        return new AuthResult(
                jwtService.generateAccessToken(user),
                rawRefreshToken,
                jwtService.accessTtlSeconds(),
                summary(user)
        );
    }

    private UserSummary summary(User user) {
        StudentProfile student = studentProfileRepository.findByUser_Id(user.getId()).orElse(null);
        CompanyProfile company = companyProfileRepository.findByUser_Id(user.getId()).orElse(null);
        return UserSummary.from(user, student, company);
    }

    private String newRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid login or password.");
    }

    private ApiException invalidRefreshToken() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_REFRESH_TOKEN",
                "Your session has expired. Please sign in again."
        );
    }
}
