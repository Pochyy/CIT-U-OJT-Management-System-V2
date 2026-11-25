package com.citu.ojt.certificate.api;

import java.time.LocalDateTime;

public record CertificateVerificationResponse(
        String serial,
        String studentName,
        String studentNumber,
        String companyName,
        String positionTitle,
        double completedHours,
        LocalDateTime issuedAt,
        boolean valid,
        boolean revoked,
        String revocationReason
) {
}
