package com.citu.ojt.coordinator.api;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CoordinatorMoaRequest(
        @Size(max = 150) String reference,
        LocalDate validFrom,
        LocalDate validUntil
) {
}
