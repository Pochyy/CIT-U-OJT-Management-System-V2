package com.citu.ojt.certificate.api;

public record EligibleInternResponse(
        Long applicationId,
        String studentName,
        String studentNumber,
        double completedHours,
        double requiredHours,
        double progressPercent,
        boolean eligible,
        boolean issued,
        boolean completionSignedOff,
        Long certificateId
) {
}
