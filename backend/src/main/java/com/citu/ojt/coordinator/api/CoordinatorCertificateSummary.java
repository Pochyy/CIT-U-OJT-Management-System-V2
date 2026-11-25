package com.citu.ojt.coordinator.api;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.certificate.domain.Certificate;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.User;

import java.time.LocalDateTime;

public record CoordinatorCertificateSummary(
        Long id,
        String serial,
        String verificationCode,
        String studentName,
        String studentNumber,
        String companyName,
        String positionTitle,
        LocalDateTime issuedAt,
        boolean revoked,
        String revocationReason
) {

    public static CoordinatorCertificateSummary from(Certificate certificate) {
        Application application = certificate.getApplication();
        StudentProfile student = application.getStudent();
        User user = student.getUser();
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();

        return new CoordinatorCertificateSummary(
                certificate.getId(),
                certificate.getSerial(),
                certificate.getVerificationCode(),
                name.isBlank() ? student.getStudentNumber() : name,
                student.getStudentNumber(),
                application.getInternship().getCompany().getCompanyName(),
                application.getInternship().getPositionTitle(),
                certificate.getIssuedAt(),
                certificate.getRevokedAt() != null,
                certificate.getRevocationReason()
        );
    }
}
