package com.citu.ojt.evaluation.repository;

import com.citu.ojt.evaluation.domain.Evaluation;
import com.citu.ojt.evaluation.domain.EvaluationRole;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "template",

            "evaluator",
            "scores",
            "scores.criterion"
    })
    List<Evaluation> findByApplication_IdOrderBySubmittedAtDesc(Long applicationId);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "template",

            "evaluator",
            "scores",
            "scores.criterion"
    })
    Optional<Evaluation> findByApplication_IdAndEvaluatorRole(Long applicationId, EvaluationRole role);

    boolean existsByApplication_IdAndEvaluatorRole(Long applicationId, EvaluationRole role);

    @EntityGraph(attributePaths = {
            "application",
            "application.student",
            "application.student.user",
            "application.internship",
            "application.internship.company",
            "template",
            "evaluator",
            "scores",
            "scores.criterion"
    })
    List<Evaluation> findByApplication_Internship_Company_IdOrderBySubmittedAtDesc(Long companyId);
}
