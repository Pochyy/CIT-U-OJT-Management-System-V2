package com.citu.ojt.evaluation.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record EvaluationSubmitRequest(
        @NotNull Long templateId,
        @Size(max = 2000) String comments,
        @NotNull List<@Valid ScoreRequest> scores
) {

    public record ScoreRequest(
            @NotNull Long criterionId,
            @NotNull BigDecimal score,
            @Size(max = 500) String comment
    ) {
    }
}
