package com.citu.ojt.placement.api;

import com.citu.ojt.placement.domain.PlacementStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record PlacementUpdateRequest(
        Long supervisorId,
        LocalDate endDate,
        @NotNull PlacementStatus status
) {
}
