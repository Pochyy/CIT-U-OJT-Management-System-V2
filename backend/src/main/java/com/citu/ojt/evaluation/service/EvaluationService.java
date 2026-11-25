package com.citu.ojt.evaluation.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.evaluation.api.EvaluationFormResponse;
import com.citu.ojt.evaluation.api.EvaluationResponse;
import com.citu.ojt.evaluation.api.EvaluationSubmitRequest;
import com.citu.ojt.evaluation.api.EvaluationTemplateResponse;
import com.citu.ojt.evaluation.domain.Evaluation;
import com.citu.ojt.evaluation.domain.EvaluationCriterion;
import com.citu.ojt.evaluation.domain.EvaluationRole;
import com.citu.ojt.evaluation.domain.EvaluationScore;
import com.citu.ojt.evaluation.domain.EvaluationTemplate;
import com.citu.ojt.evaluation.repository.EvaluationRepository;
import com.citu.ojt.evaluation.repository.EvaluationTemplateRepository;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EvaluationService {

    private final EvaluationRepository evaluationRepository;
    private final EvaluationTemplateRepository templateRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final OjtAccessService accessService;
    private final AuditService auditService;
    private final Clock clock;

    public EvaluationService(
            EvaluationRepository evaluationRepository,
            EvaluationTemplateRepository templateRepository,
            ApplicationRepository applicationRepository,
            UserRepository userRepository,
            OjtAccessService accessService,
            AuditService auditService,
            Clock clock
    ) {
        this.evaluationRepository = evaluationRepository;
        this.templateRepository = templateRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public EvaluationFormResponse studentForm(Long studentUserId) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        return form(application, EvaluationRole.STUDENT);
    }

    @Transactional
    public EvaluationResponse submitStudent(Long studentUserId, EvaluationSubmitRequest request) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        return submit(application, EvaluationRole.STUDENT, studentUserId, request);
    }

    @Transactional(readOnly = true)
    public List<EvaluationResponse> listForStudent(Long studentUserId) {
        Application application = accessService.requireAcceptedForStudent(studentUserId);
        return listForApplication(application.getId());
    }

    @Transactional(readOnly = true)
    public EvaluationFormResponse companyForm(Long companyUserId, Long applicationId) {
        Application application = requireCompanyApplication(companyUserId, applicationId);
        return form(application, EvaluationRole.SUPERVISOR);
    }

    @Transactional
    public EvaluationResponse submitCompany(
            Long companyUserId,
            Long applicationId,
            EvaluationSubmitRequest request
    ) {
        Application application = requireCompanyApplication(companyUserId, applicationId);
        return submit(application, EvaluationRole.SUPERVISOR, companyUserId, request);
    }

    @Transactional(readOnly = true)
    public List<EvaluationResponse> listForCompany(Long companyUserId) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        return evaluationRepository
                .findByApplication_Internship_Company_IdOrderBySubmittedAtDesc(company.getId())
                .stream()
                .map(EvaluationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EvaluationFormResponse coordinatorForm(Long applicationId) {
        return form(requireAcceptedApplication(applicationId), EvaluationRole.COORDINATOR);
    }

    @Transactional
    public EvaluationResponse submitCoordinator(
            Long coordinatorUserId,
            Long applicationId,
            EvaluationSubmitRequest request
    ) {
        return submit(
                requireAcceptedApplication(applicationId),
                EvaluationRole.COORDINATOR,
                coordinatorUserId,
                request
        );
    }

    @Transactional(readOnly = true)
    public List<EvaluationResponse> listForApplication(Long applicationId) {
        return evaluationRepository.findByApplication_IdOrderBySubmittedAtDesc(applicationId).stream()
                .map(EvaluationResponse::from)
                .toList();
    }

    private EvaluationFormResponse form(Application application, EvaluationRole role) {
        EvaluationTemplate template = templateRepository
                .findFirstByRoleAndActiveTrueOrderByCreatedAtDesc(role)
                .orElse(null);
        EvaluationResponse evaluation = evaluationRepository
                .findByApplication_IdAndEvaluatorRole(application.getId(), role)
                .map(EvaluationResponse::from)
                .orElse(null);

        return new EvaluationFormResponse(
                template == null ? null : EvaluationTemplateResponse.from(template),
                evaluation
        );
    }

    private EvaluationResponse submit(
            Application application,
            EvaluationRole role,
            Long evaluatorUserId,
            EvaluationSubmitRequest request
    ) {
        EvaluationTemplate template = templateRepository.findById(request.templateId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "EVALUATION_TEMPLATE_NOT_FOUND",
                        "Evaluation template was not found."));
        if (!template.isActive() || template.getRole() != role) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EVALUATION_TEMPLATE_INVALID",
                    "This template is not the active template for your role.");
        }
        if (evaluationRepository.existsByApplication_IdAndEvaluatorRole(application.getId(), role)) {
            throw new ApiException(HttpStatus.CONFLICT, "EVALUATION_ALREADY_SUBMITTED",
                    "An evaluation has already been submitted for this role.");
        }

        Map<Long, EvaluationSubmitRequest.ScoreRequest> scoresByCriterion = new HashMap<>();
        for (EvaluationSubmitRequest.ScoreRequest score : request.scores()) {
            if (scoresByCriterion.put(score.criterionId(), score) != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_CRITERION",
                        "Each criterion can only be scored once.");
            }
        }
        if (scoresByCriterion.size() != template.getCriteria().size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INCOMPLETE_EVALUATION",
                    "Every criterion must be scored.");
        }

        BigDecimal weighted = BigDecimal.ZERO;
        BigDecimal weightTotal = BigDecimal.ZERO;
        Evaluation evaluation = new Evaluation();
        evaluation.setApplication(application);
        evaluation.setTemplate(template);
        evaluation.setEvaluator(userRepository.getReferenceById(evaluatorUserId));
        evaluation.setEvaluatorRole(role);
        evaluation.setStatus("SUBMITTED");
        evaluation.setComments(request.comments() == null || request.comments().isBlank()
                ? null
                : request.comments().trim());
        evaluation.setSubmittedAt(LocalDateTime.now(clock));

        for (EvaluationCriterion criterion : template.getCriteria()) {
            EvaluationSubmitRequest.ScoreRequest scoreRequest = scoresByCriterion.get(criterion.getId());
            if (scoreRequest == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INCOMPLETE_EVALUATION",
                        "Every criterion must be scored.");
            }
            BigDecimal score = scoreRequest.score();
            if (score.compareTo(BigDecimal.ZERO) < 0
                    || score.compareTo(criterion.getMaxScore()) > 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SCORE",
                        "Scores must be between zero and the criterion maximum.");
            }

            weighted = weighted.add(score
                    .divide(criterion.getMaxScore(), 4, RoundingMode.HALF_UP)
                    .multiply(criterion.getWeight()));
            weightTotal = weightTotal.add(criterion.getWeight());

            EvaluationScore evaluationScore = new EvaluationScore();
            evaluationScore.setCriterion(criterion);
            evaluationScore.setScore(score);
            evaluationScore.setComment(scoreRequest.comment() == null
                    || scoreRequest.comment().isBlank()
                    ? null
                    : scoreRequest.comment().trim());
            evaluation.addScore(evaluationScore);
        }

        BigDecimal total = weightTotal.compareTo(BigDecimal.ZERO) == 0
                ? BigDecimal.ZERO
                : weighted.multiply(BigDecimal.valueOf(100))
                        .divide(weightTotal, 1, RoundingMode.HALF_UP);
        evaluation.setTotalScore(total);
        evaluation = evaluationRepository.save(evaluation);

        auditService.record(evaluatorUserId, "EVALUATION_SUBMIT", "EVALUATION", evaluation.getId(), null,
                Map.of("applicationId", application.getId(), "role", role.name(),
                        "totalScore", evaluation.getTotalScore()));
        return EvaluationResponse.from(evaluation);
    }

    private Application requireCompanyApplication(Long companyUserId, Long applicationId) {
        CompanyProfile company = accessService.requireCompany(companyUserId);
        Application application = applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found."));
        accessService.assertCompanyOwns(application, company);
        if (application.getStatus() != ApplicationStatus.ACCEPTED) {
            throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_NOT_ACCEPTED",
                    "Evaluations are only available for accepted placements.");
        }
        return application;
    }

    private Application requireAcceptedApplication(Long applicationId) {
        Application application = applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found."));
        if (application.getStatus() != ApplicationStatus.ACCEPTED) {
            throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_NOT_ACCEPTED",
                    "Evaluations are only available for accepted placements.");
        }
        return application;
    }
}
