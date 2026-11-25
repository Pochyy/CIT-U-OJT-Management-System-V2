package com.citu.ojt.certificate.api;

import jakarta.validation.constraints.NotNull;

public record CertificateIssueRequest(
        @NotNull Long applicationId
) {
}
