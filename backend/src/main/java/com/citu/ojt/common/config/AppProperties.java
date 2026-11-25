package com.citu.ojt.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid Jwt jwt,
        @Valid Cors cors,
        @Valid Cookie cookie,
        @Valid Seed seed
) {

    public record Jwt(
            @NotBlank @Size(min = 64, message = "JWT secret must be at least 64 characters") String secret,
            @NotNull Duration accessTtl,
            @NotNull Duration refreshTtl,
            @NotBlank String issuer
    ) {
    }

    public record Cors(@NotEmpty List<String> allowedOrigins) {
    }

    public record Cookie(boolean secure) {
    }

    public record Seed(
            boolean enabled,
            String coordinatorEmail,
            String coordinatorPassword,
            String studentNumber,
            String studentEmail,
            String studentPassword,
            String companyEmail,
            String companyPassword
    ) {
    }
}
