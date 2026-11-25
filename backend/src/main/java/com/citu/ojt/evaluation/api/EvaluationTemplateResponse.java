package com.citu.ojt.evaluation.api;

import com.citu.ojt.evaluation.domain.EvaluationTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record EvaluationTemplateResponse(
        Long id,
        String name,
        String role,
        boolean active,
        List<CriterionResponse> criteria,
        LocalDateTime createdAt
) {

    public record CriterionResponse(
            Long id,
            String label,
            String description,
            BigDecimal maxScore,
            BigDecimal weight,
            int displayOrder
    ) {
    }

    public static EvaluationTemplateResponse from(EvaluationTemplate template) {
        return new EvaluationTemplateResponse(
                template.getId(),
                template.getName(),
                template.getRole().name(),
                template.isActive(),
                template.getCriteria().stream()
                        .map(criterion -> new CriterionResponse(
                                criterion.getId(),
                                criterion.getLabel(),
                                criterion.getDescription(),
                                criterion.getMaxScore(),
                                criterion.getWeight(),
                                criterion.getDisplayOrder()))
                        .toList(),
                template.getCreatedAt()
        );
    }
}
