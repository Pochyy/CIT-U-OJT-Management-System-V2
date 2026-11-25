package com.citu.ojt.evaluation.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.evaluation.api.EvaluationTemplateRequest;
import com.citu.ojt.evaluation.api.EvaluationTemplateResponse;
import com.citu.ojt.evaluation.domain.EvaluationCriterion;
import com.citu.ojt.evaluation.domain.EvaluationRole;
import com.citu.ojt.evaluation.domain.EvaluationTemplate;
import com.citu.ojt.evaluation.repository.EvaluationTemplateRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class EvaluationTemplateService {

    private final EvaluationTemplateRepository templateRepository;
    private final AuditService auditService;

    public EvaluationTemplateService(
            EvaluationTemplateRepository templateRepository,
            AuditService auditService
    ) {
        this.templateRepository = templateRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<EvaluationTemplateResponse> list() {
        return templateRepository.findAllByOrderByRoleAscNameAsc().stream()
                .map(EvaluationTemplateResponse::from)
                .toList();
    }

    @Transactional
    public EvaluationTemplateResponse create(EvaluationTemplateRequest request, Long actorId) {
        if (request.criteria() == null || request.criteria().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "TEMPLATE_CRITERIA_REQUIRED",
                    "An evaluation template needs at least one criterion.");
        }

        EvaluationTemplate template = new EvaluationTemplate();
        template.setName(request.name().trim());
        template.setRole(request.role());
        boolean active = request.active()
                || templateRepository.findByRoleAndActiveTrue(request.role()).isEmpty();
        template.setActive(active);

        int order = 0;
        for (EvaluationTemplateRequest.CriterionRequest criterionRequest : request.criteria()) {
            EvaluationCriterion criterion = new EvaluationCriterion();
            criterion.setLabel(criterionRequest.label().trim());
            criterion.setDescription(criterionRequest.description() == null
                    || criterionRequest.description().isBlank()
                    ? null
                    : criterionRequest.description().trim());
            criterion.setMaxScore(criterionRequest.maxScore());
            criterion.setWeight(criterionRequest.weight());
            criterion.setDisplayOrder(criterionRequest.displayOrder() == 0
                    ? order
                    : criterionRequest.displayOrder());
            template.addCriterion(criterion);
            order++;
        }

        if (active) {
            deactivateOthers(template.getRole(), null);
        }
        template = templateRepository.save(template);
        auditService.record(actorId, "EVALUATION_TEMPLATE_CREATE", "EVALUATION_TEMPLATE", template.getId(),
                null, Map.of("name", template.getName(), "role", template.getRole().name()));
        return EvaluationTemplateResponse.from(template);
    }

    @Transactional
    public EvaluationTemplateResponse activate(Long id, Long actorId) {
        EvaluationTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "EVALUATION_TEMPLATE_NOT_FOUND",
                        "Evaluation template was not found."));
        deactivateOthers(template.getRole(), template.getId());
        template.setActive(true);
        template = templateRepository.save(template);
        auditService.record(actorId, "EVALUATION_TEMPLATE_ACTIVATE", "EVALUATION_TEMPLATE", template.getId(),
                null, Map.of("role", template.getRole().name()));
        return EvaluationTemplateResponse.from(template);
    }

    private void deactivateOthers(EvaluationRole role, Long keepId) {
        List<EvaluationTemplate> templates = templateRepository.findByRoleAndActiveTrue(role);
        for (EvaluationTemplate template : templates) {
            if (keepId == null || !template.getId().equals(keepId)) {
                template.setActive(false);
            }
        }
        templateRepository.saveAll(templates);
    }
}
