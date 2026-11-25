package com.citu.ojt.certificate.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class CertificatePdfServiceTest {

    @Test
    void generatesPdfDocumentWithQrCode() {
        byte[] pdf = new CertificatePdfService(new QrCodeService()).generate(
                "Demo Student",
                "2026-0001",
                "Demo Partner Company",
                "Software Engineering Intern",
                486,
                "Demo Company",
                "June 1, 2026",
                "CITU-OJT-2026-ABCDEF12",
                "ABCDEF1234",
                "http://localhost:5174/verify-certificate?code=ABCDEF1234"
        );

        assertThat(pdf.length).isGreaterThan(500);
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }
}
