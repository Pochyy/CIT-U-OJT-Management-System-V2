package com.citu.ojt.evaluation.api;

public record EvaluationFormResponse(
        EvaluationTemplateResponse template,
        EvaluationResponse evaluation
) {
}
