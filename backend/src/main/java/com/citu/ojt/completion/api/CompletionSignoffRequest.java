package com.citu.ojt.completion.api;

import jakarta.validation.constraints.Size;

public record CompletionSignoffRequest(
        boolean exitInterviewComplete,
        boolean clearanceComplete,
        @Size(max = 1000) String notes
) {
}
