package com.citu.ojt.auth.api;

import com.citu.ojt.auth.service.RefreshCookieService;
import com.citu.ojt.auth.service.SessionService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth/sessions")
@PreAuthorize("isAuthenticated()")
public class SessionController {

    private final SessionService sessionService;
    private final RefreshCookieService refreshCookieService;

    public SessionController(SessionService sessionService, RefreshCookieService refreshCookieService) {
        this.sessionService = sessionService;
        this.refreshCookieService = refreshCookieService;
    }

    @GetMapping
    public ResponseEntity<List<SessionResponse>> list(
            @CurrentUser AuthPrincipal principal,
            @CookieValue(name = AuthController.REFRESH_COOKIE, required = false) String refreshToken
    ) {
        return ResponseEntity.ok(sessionService.list(principal.userId(), refreshToken));
    }

    @DeleteMapping("/{familyId}")
    public ResponseEntity<Void> revoke(
            @CurrentUser AuthPrincipal principal,
            @PathVariable String familyId
    ) {
        sessionService.revoke(principal.userId(), familyId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/revoke-others")
    public ResponseEntity<Void> revokeOthers(
            @CurrentUser AuthPrincipal principal,
            @CookieValue(name = AuthController.REFRESH_COOKIE, required = false) String refreshToken
    ) {
        sessionService.revokeOthers(principal.userId(), refreshToken);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/revoke-all")
    public ResponseEntity<Void> revokeAll(@CurrentUser AuthPrincipal principal) {
        sessionService.revokeAll(principal.userId());
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookieService.clear().toString())
                .build();
    }
}
