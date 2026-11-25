package com.citu.ojt.completion.api;

import java.time.LocalDateTime;

public record CompletionStatusResponse(
        Long applicationId,
        Long studentId,
        String studentName,
        String studentNumber,
        String positionTitle,
        String companyName,
        boolean documentsVerified,
        boolean hoursComplete,
        boolean evaluationsComplete,
        boolean studentEvaluation,
        boolean supervisorEvaluation,
        boolean coordinatorEvaluation,
        boolean exitInterviewComplete,
        boolean clearanceComplete,
        boolean signedOff,
        double completedHours,
        double requiredHours,
        LocalDateTime signedOffAt,
        String signedOffBy,
        String notes
) {
}
