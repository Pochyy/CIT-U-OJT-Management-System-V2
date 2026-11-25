package com.citu.ojt.security;

import com.citu.ojt.common.config.AppProperties;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET =
            "test-only-secret-that-is-long-enough-for-hs512-signing-and-verification-1234567890";

    private final AppProperties properties = new AppProperties(
            new AppProperties.Jwt(SECRET, Duration.ofMinutes(15), Duration.ofDays(7), "citu-ojt-test"),
            new AppProperties.Cors(List.of("http://localhost:5173")),
            new AppProperties.Cookie(false),
            new AppProperties.Seed(false, null, null, null, null, null, null, null)
    );

    @Test
    void generatesAndParsesAccessToken() {
        JwtService jwtService = new JwtService(properties, Clock.systemUTC());

        User user = new User();
        user.setId(42L);
        user.setEmail("coordinator@citu.edu");
        user.setRole(Role.COORDINATOR);

        String token = jwtService.generateAccessToken(user);
        Claims claims = jwtService.parse(token);

        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.getIssuer()).isEqualTo("citu-ojt-test");
        assertThat(claims.get("role", String.class)).isEqualTo("COORDINATOR");
        assertThat(claims.get("email", String.class)).isEqualTo("coordinator@citu.edu");

        Instant issuedAt = claims.getIssuedAt().toInstant();
        Instant expiresAt = claims.getExpiration().toInstant();
        assertThat(Duration.between(issuedAt, expiresAt)).isEqualTo(Duration.ofMinutes(15));
        assertThat(jwtService.accessTtlSeconds()).isEqualTo(900);

        String secondToken = jwtService.generateAccessToken(user);
        assertThat(secondToken).isNotEqualTo(token);
    }
}
