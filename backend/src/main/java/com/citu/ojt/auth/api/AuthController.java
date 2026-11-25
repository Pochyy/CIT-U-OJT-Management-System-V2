package com.citu.ojt.auth.api;

import com.citu.ojt.auth.service.AccountRecoveryService;
import com.citu.ojt.auth.service.AuthResult;
import com.citu.ojt.auth.service.AuthService;
import com.citu.ojt.auth.service.RefreshCookieService;
import com.citu.ojt.common.config.AppProperties;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public static final String REFRESH_COOKIE = "ojt_refresh";

    private final AuthService authService;
    private final AccountRecoveryService accountRecoveryService;
    private final RefreshCookieService refreshCookieService;
    private final AppProperties properties;

    public AuthController(
            AuthService authService,
            AccountRecoveryService accountRecoveryService,
            RefreshCookieService refreshCookieService,
            AppProperties properties
    ) {
        this.authService = authService;
        this.accountRecoveryService = accountRecoveryService;
        this.refreshCookieService = refreshCookieService;
        this.properties = properties;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResult result = authService.login(
                request,
                httpRequest.getHeader(HttpHeaders.USER_AGENT),
                clientIp(httpRequest)
        );
        return withRefreshCookie(result);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletRequest httpRequest
    ) {
        AuthResult result = authService.refresh(
                refreshToken,
                httpRequest.getHeader(HttpHeaders.USER_AGENT),
                clientIp(httpRequest)
        );
        return withRefreshCookie(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken
    ) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookieService.clear().toString())
                .build();
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserSummary> me(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(authService.me(principal.userId()));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        accountRecoveryService.requestPasswordReset(request.email(), clientIp(httpRequest));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        accountRecoveryService.resetPassword(
                request.token(), request.newPassword(), clientIp(httpRequest));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> changePassword(
            @CurrentUser AuthPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        accountRecoveryService.changePassword(
                principal.userId(), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookieService.clear().toString())
                .build();
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletRequest httpRequest
    ) {
        accountRecoveryService.verifyEmail(request.token(), clientIp(httpRequest));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/verify-email/resend")
    public ResponseEntity<Void> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request,
            HttpServletRequest httpRequest
    ) {
        accountRecoveryService.requestVerification(request.email(), clientIp(httpRequest));
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AuthResponse> withRefreshCookie(AuthResult result) {
        AuthResponse body = new AuthResponse(
                result.accessToken(),
                "Bearer",
                result.expiresIn(),
                result.user()
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        refreshCookieService.create(result.refreshToken(), properties.jwt().refreshTtl()).toString())
                .body(body);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
