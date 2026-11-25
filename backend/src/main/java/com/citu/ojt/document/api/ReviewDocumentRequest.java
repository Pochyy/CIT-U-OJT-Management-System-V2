package com.citu.ojt.document.api;

import com.citu.ojt.document.domain.DocumentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewDocumentRequest(
        @NotNull DocumentStatus status,
        @Size(max = 1000) String remarks
) {
}
