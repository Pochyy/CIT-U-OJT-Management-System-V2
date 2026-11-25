package com.citu.ojt.certificate.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CertificateRevokeRequest(
        @NotBlank @Size(max = 1000) String reason
) {
}
