package com.citu.ojt.journal.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record JournalRequest(
        @NotNull LocalDate weekStart,
        @NotBlank @Size(max = 4000) String summary
) {
}
