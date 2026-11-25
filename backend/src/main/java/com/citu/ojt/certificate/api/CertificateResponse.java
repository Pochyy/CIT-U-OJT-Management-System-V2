package com.citu.ojt.certificate.api;

import java.time.LocalDateTime;

public record CertificateResponse(
        Long id,
        Long applicationId,
        String studentName,
        String studentNumber,
        String companyName,
        String positionTitle,
        double completedHours,
        double requiredHours,
        String serial,
        String verificationCode,
        LocalDateTime issuedAt,
        String downloadUrl,
        boolean revoked,
        String revocationReason,
        Long replacesCertificateId
) {
}
