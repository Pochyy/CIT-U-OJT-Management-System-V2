package com.citu.ojt.evaluation.api;

import com.citu.ojt.evaluation.domain.EvaluationRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record EvaluationTemplateRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull EvaluationRole role,
        boolean active,
        @NotEmpty List<@Valid CriterionRequest> criteria
) {

    public record CriterionRequest(
            @NotBlank @Size(max = 150) String label,
            @Size(max = 500) String description,
            @NotNull @DecimalMin("0.01") BigDecimal maxScore,
            @NotNull @DecimalMin("0.01") BigDecimal weight,
            int displayOrder
    ) {
    }
}
