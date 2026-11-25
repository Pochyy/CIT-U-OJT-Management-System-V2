package com.citu.ojt.evaluation.service;

import com.citu.ojt.application.domain.Application;
import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.repository.ApplicationRepository;
import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.common.service.OjtAccessService;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.evaluation.api.EvaluationSubmitRequest;
import com.citu.ojt.evaluation.domain.Evaluation;
import com.citu.ojt.evaluation.domain.EvaluationCriterion;
import com.citu.ojt.evaluation.domain.EvaluationRole;
import com.citu.ojt.evaluation.domain.EvaluationTemplate;
import com.citu.ojt.evaluation.repository.EvaluationRepository;
import com.citu.ojt.evaluation.repository.EvaluationTemplateRepository;
import com.citu.ojt.internship.domain.Internship;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EvaluationServiceTest {

    @Mock
    private EvaluationRepository evaluationRepository;
    @Mock
    private EvaluationTemplateRepository templateRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OjtAccessService accessService;
    @Mock
    private AuditService auditService;

    private EvaluationService evaluationService;
    private Application application;
    private EvaluationTemplate template;
    private EvaluationCriterion firstCriterion;
    private EvaluationCriterion secondCriterion;

    @BeforeEach
    void setUp() {
        evaluationService = new EvaluationService(
                evaluationRepository,
                templateRepository,
                applicationRepository,
                userRepository,
                accessService,
                auditService,
                Clock.fixed(Instant.parse("2026-06-01T00:00:00Z"), ZoneOffset.UTC)
        );

        User studentUser = new User();
        studentUser.setId(2L);
        studentUser.setEmail("student@example.com");
        studentUser.setFirstName("Demo");
        studentUser.setLastName("Student");
        studentUser.setRole(Role.STUDENT);

        StudentProfile student = new StudentProfile();
        student.setId(10L);
        student.setStudentNumber("2026-0001");
        student.setUser(studentUser);

        User companyUser = new User();
        companyUser.setId(3L);
        companyUser.setEmail("company@example.com");
        companyUser.setFirstName("Demo");
        companyUser.setLastName("Company");
        companyUser.setRole(Role.COMPANY);

        CompanyProfile company = new CompanyProfile();
        company.setId(1L);
        company.setCompanyName("Demo Partner Company");
        company.setUser(companyUser);

        Internship internship = new Internship();
        ReflectionTestUtils.setField(internship, "id", 20L);
        internship.setCompany(company);
        internship.setPositionTitle("Software Engineering Intern");
        internship.setRequiredHours(BigDecimal.valueOf(486));
        internship.setStartDate(LocalDate.of(2026, 3, 2));

        application = new Application();
        ReflectionTestUtils.setField(application, "id", 30L);
        application.setStudent(student);
        application.setInternship(internship);
        application.setStatus(ApplicationStatus.ACCEPTED);
        application.setAppliedAt(LocalDateTime.of(2026, 2, 1, 0, 0));

        template = new EvaluationTemplate();
        template.setId(60L);
        template.setName("Supervisor rubric");
        template.setRole(EvaluationRole.STUDENT);
        template.setActive(true);

        firstCriterion = new EvaluationCriterion();
        firstCriterion.setId(70L);
        firstCriterion.setLabel("Professionalism");
        firstCriterion.setMaxScore(BigDecimal.valueOf(5));
        firstCriterion.setWeight(BigDecimal.ONE);
        firstCriterion.setDisplayOrder(0);
        template.addCriterion(firstCriterion);

        secondCriterion = new EvaluationCriterion();
        secondCriterion.setId(71L);
        secondCriterion.setLabel("Technical output");
        secondCriterion.setMaxScore(BigDecimal.TEN);
        secondCriterion.setWeight(BigDecimal.valueOf(2));
        secondCriterion.setDisplayOrder(1);
        template.addCriterion(secondCriterion);

        when(accessService.requireAcceptedForStudent(2L)).thenReturn(application);
        when(templateRepository.findById(60L)).thenReturn(Optional.of(template));
        when(userRepository.getReferenceById(2L)).thenReturn(studentUser);
        when(evaluationRepository.save(any(Evaluation.class))).thenAnswer(invocation -> {
            Evaluation evaluation = invocation.getArgument(0);
            ReflectionTestUtils.setField(evaluation, "id", 80L);
            return evaluation;
        });
    }

    @Test
    void calculatesWeightedPercentage() {
        var response = evaluationService.submitStudent(2L, new EvaluationSubmitRequest(
                60L,
                "Solid internship performance.",
                List.of(
                        new EvaluationSubmitRequest.ScoreRequest(
                                70L, BigDecimal.valueOf(4), null),
                        new EvaluationSubmitRequest.ScoreRequest(
                                71L, BigDecimal.valueOf(8), "Strong delivery")
                )
        ));

        assertThat(response.id()).isEqualTo(80L);
        assertThat(response.totalScore()).isEqualByComparingTo("80.0");
        assertThat(response.evaluatorRole()).isEqualTo("STUDENT");
        assertThat(response.scores()).hasSize(2);
        assertThat(response.studentName()).isEqualTo("Demo Student");
    }

    @Test
    void rejectsMissingCriteria() {
        assertThatThrownBy(() -> evaluationService.submitStudent(2L, new EvaluationSubmitRequest(
                60L,
                null,
                List.of(new EvaluationSubmitRequest.ScoreRequest(
                        70L, BigDecimal.valueOf(4), null))
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("INCOMPLETE_EVALUATION"));
    }

    @Test
    void rejectsScoresAboveCriterionMaximum() {
        assertThatThrownBy(() -> evaluationService.submitStudent(2L, new EvaluationSubmitRequest(
                60L,
                null,
                List.of(
                        new EvaluationSubmitRequest.ScoreRequest(
                                70L, BigDecimal.valueOf(6), null),
                        new EvaluationSubmitRequest.ScoreRequest(
                                71L, BigDecimal.valueOf(8), null)
                )
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("INVALID_SCORE"));
    }

    @Test
    void rejectsTemplateForAnotherRole() {
        template.setRole(EvaluationRole.SUPERVISOR);

        assertThatThrownBy(() -> evaluationService.submitStudent(2L, new EvaluationSubmitRequest(
                60L,
                null,
                List.of(
                        new EvaluationSubmitRequest.ScoreRequest(
                                70L, BigDecimal.valueOf(4), null),
                        new EvaluationSubmitRequest.ScoreRequest(
                                71L, BigDecimal.valueOf(8), null)
                )
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("EVALUATION_TEMPLATE_INVALID"));
    }

    @Test
    void rejectsSecondSubmissionForSameRole() {
        when(evaluationRepository.existsByApplication_IdAndEvaluatorRole(
                30L, EvaluationRole.STUDENT)).thenReturn(true);

        assertThatThrownBy(() -> evaluationService.submitStudent(2L, new EvaluationSubmitRequest(
                60L,
                null,
                List.of(
                        new EvaluationSubmitRequest.ScoreRequest(
                                70L, BigDecimal.valueOf(4), null),
                        new EvaluationSubmitRequest.ScoreRequest(
                                71L, BigDecimal.valueOf(8), null)
                )
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("EVALUATION_ALREADY_SUBMITTED"));
    }

    @Test
    void rejectsEvaluationForANonAcceptedPlacement() {
        application.setStatus(ApplicationStatus.SUBMITTED);
        when(applicationRepository.findWithDetailsById(30L)).thenReturn(Optional.of(application));
        com.citu.ojt.company.domain.CompanyProfile company =
                application.getInternship().getCompany();
        when(accessService.requireCompany(3L)).thenReturn(company);

        assertThatThrownBy(() -> evaluationService.submitCompany(3L, 30L, new EvaluationSubmitRequest(
                60L,
                null,
                List.of(
                        new EvaluationSubmitRequest.ScoreRequest(
                                70L, BigDecimal.valueOf(4), null),
                        new EvaluationSubmitRequest.ScoreRequest(
                                71L, BigDecimal.valueOf(8), null)
                )
        )))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode())
                        .isEqualTo("APPLICATION_NOT_ACCEPTED"));
    }
}
