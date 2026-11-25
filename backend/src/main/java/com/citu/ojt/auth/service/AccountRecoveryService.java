package com.citu.ojt.auth.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.auth.domain.AccountToken;
import com.citu.ojt.auth.domain.AccountTokenPurpose;
import com.citu.ojt.auth.repository.AccountTokenRepository;
import com.citu.ojt.auth.repository.RefreshTokenRepository;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.security.Tokens;
import com.citu.ojt.notification.service.EmailService;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;

@Service
public class AccountRecoveryService {

    private static final Duration VERIFICATION_TTL = Duration.ofHours(24);
    private static final Duration RESET_TTL = Duration.ofMinutes(30);
    private static final int REQUEST_LIMIT = 5;
    private static final Duration REQUEST_WINDOW = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final AccountTokenRepository accountTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final EmailService emailService;
    private final AuditService auditService;
    private final AuthRateLimiter authRateLimiter;
    private final Clock clock;
    private final String frontendUrl;

    public AccountRecoveryService(
            UserRepository userRepository,
            AccountTokenRepository accountTokenRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy,
            EmailService emailService,
            AuditService auditService,
            AuthRateLimiter authRateLimiter,
            Clock clock,
            @Value("${app.frontend-url:http://localhost:5174}") String frontendUrl
    ) {
        this.userRepository = userRepository;
        this.accountTokenRepository = accountTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.emailService = emailService;
        this.auditService = auditService;
        this.authRateLimiter = authRateLimiter;
        this.clock = clock;
        this.frontendUrl = stripTrailingSlash(frontendUrl);
    }

    @Transactional
    public void sendVerification(User user) {
        if (user.getEmail() == null || user.getEmail().isBlank() || user.getEmailVerifiedAt() != null) {
            return;
        }

        String rawToken = issueToken(user, AccountTokenPurpose.EMAIL_VERIFICATION, VERIFICATION_TTL);
        String link = frontendUrl + "/verify-email?token=" + rawToken;
        emailService.send(
                user.getEmail(),
                "Verify your CIT-U OJT email",
                """
                        Verify your CIT-U OJT account email.

                        Open this link to verify your email address:
                        %s

                        This link expires in 24 hours. If you did not create this account, ignore this email.
                        """.formatted(link)
        );
    }

    @Transactional
    public void requestVerification(String email, String ipAddress) {
        String normalized = normalizeEmail(email);
        String key = requestKey("verify", ipAddress, normalized);
        authRateLimiter.check(key, REQUEST_LIMIT, REQUEST_WINDOW);
        authRateLimiter.record(key, REQUEST_WINDOW);

        userRepository.findByEmailIgnoreCase(normalized).ifPresent(this::sendVerification);
    }

    @Transactional
    public void requestPasswordReset(String email, String ipAddress) {
        String normalized = normalizeEmail(email);
        String key = requestKey("reset", ipAddress, normalized);
        authRateLimiter.check(key, REQUEST_LIMIT, REQUEST_WINDOW);
        authRateLimiter.record(key, REQUEST_WINDOW);

        userRepository.findByEmailIgnoreCase(normalized).ifPresent(user -> {
            String rawToken = issueToken(user, AccountTokenPurpose.PASSWORD_RESET, RESET_TTL);
            String link = frontendUrl + "/reset-password?token=" + rawToken;
            emailService.send(
                    user.getEmail(),
                    "Reset your CIT-U OJT password",
                    """
                            A password reset was requested for your CIT-U OJT account.

                            Open this link to choose a new password:
                            %s

                            This link expires in 30 minutes. If you did not request this, ignore this email.
                            """.formatted(link)
            );
        });
    }

    @Transactional
    public void verifyEmail(String rawToken, String ipAddress) {
        String key = "verify-submit|" + ip(ipAddress);
        authRateLimiter.check(key, 20, REQUEST_WINDOW);
        authRateLimiter.record(key, REQUEST_WINDOW);

        AccountToken token = requireToken(rawToken, AccountTokenPurpose.EMAIL_VERIFICATION, "INVALID_VERIFICATION_TOKEN");
        LocalDateTime now = LocalDateTime.now(clock);

        token.setUsedAt(now);
        User user = token.getUser();
        user.setEmailVerifiedAt(now);
        userRepository.save(user);
        accountTokenRepository.save(token);
        auditService.record(user.getId(), "EMAIL_VERIFIED", "USER", user.getId(), null,
                Map.of("email", user.getEmail()));
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword, String ipAddress) {
        String key = "reset-submit|" + ip(ipAddress);
        authRateLimiter.check(key, 10, REQUEST_WINDOW);
        authRateLimiter.record(key, REQUEST_WINDOW);
        passwordPolicy.validate(newPassword);

        AccountToken token = requireToken(rawToken, AccountTokenPurpose.PASSWORD_RESET, "INVALID_RESET_TOKEN");
        LocalDateTime now = LocalDateTime.now(clock);
        User user = token.getUser();

        token.setUsedAt(now);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        accountTokenRepository.save(token);
        refreshTokenRepository.revokeAllForUser(user.getId(), now);
        auditService.record(user.getId(), "PASSWORD_RESET", "USER", user.getId(), null,
                Map.of("sessionsRevoked", true));
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "ACCOUNT_NOT_FOUND", "Account no longer exists."));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "CURRENT_PASSWORD_INVALID",
                    "Your current password is incorrect."
            );
        }

        passwordPolicy.validate(newPassword);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(user.getId(), LocalDateTime.now(clock));
        auditService.record(user.getId(), "PASSWORD_CHANGE", "USER", user.getId(), null,
                Map.of("sessionsRevoked", true));
    }

    private AccountToken requireToken(String rawToken, AccountTokenPurpose purpose, String code) {
        if (rawToken == null || rawToken.isBlank()) {
            throw invalidToken(code);
        }

        AccountToken token = accountTokenRepository.findByTokenHash(Tokens.sha256(rawToken.trim()))
                .orElseThrow(() -> invalidToken(code));

        LocalDateTime now = LocalDateTime.now(clock);
        if (token.getPurpose() != purpose || token.getUsedAt() != null || !token.getExpiresAt().isAfter(now)) {
            throw invalidToken(code);
        }
        return token;
    }

    private String issueToken(User user, AccountTokenPurpose purpose, Duration ttl) {
        LocalDateTime now = LocalDateTime.now(clock);
        accountTokenRepository.invalidateOutstanding(user.getId(), purpose, now);

        String rawToken = Tokens.randomToken();
        AccountToken token = new AccountToken();
        token.setUser(user);
        token.setPurpose(purpose);
        token.setTokenHash(Tokens.sha256(rawToken));
        token.setExpiresAt(now.plus(ttl));
        accountTokenRepository.save(token);
        return rawToken;
    }

    private ApiException invalidToken(String code) {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                code,
                "This link is invalid or has expired. Request a new one."
        );
    }

    private String requestKey(String action, String ipAddress, String email) {
        return action + "|" + ip(ipAddress) + "|" + email;
    }

    private String ip(String ipAddress) {
        return ipAddress == null || ipAddress.isBlank() ? "unknown" : ipAddress;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ENGLISH);
    }

    private String stripTrailingSlash(String value) {
        return value != null && value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
