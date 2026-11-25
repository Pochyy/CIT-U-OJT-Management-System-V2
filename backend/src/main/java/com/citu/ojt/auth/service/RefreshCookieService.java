package com.citu.ojt.auth.service;

import com.citu.ojt.common.config.AppProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RefreshCookieService {

    private final AppProperties properties;

    public RefreshCookieService(AppProperties properties) {
        this.properties = properties;
    }

    public ResponseCookie create(String value, Duration maxAge) {
        return ResponseCookie.from("ojt_refresh", value)
                .httpOnly(true)
                .secure(properties.cookie().secure())
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
    }

    public ResponseCookie clear() {
        return create("", Duration.ZERO);
    }
}
