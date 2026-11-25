package com.citu.ojt.application.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplicationCreateRequest(
        @NotNull Long internshipId,
        @Size(max = 4000) String coverLetter
) {
}
