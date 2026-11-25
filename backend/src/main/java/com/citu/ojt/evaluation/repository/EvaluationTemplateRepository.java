package com.citu.ojt.evaluation.repository;

import com.citu.ojt.evaluation.domain.EvaluationRole;
import com.citu.ojt.evaluation.domain.EvaluationTemplate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EvaluationTemplateRepository extends JpaRepository<EvaluationTemplate, Long> {

    @EntityGraph(attributePaths = "criteria")
    List<EvaluationTemplate> findAllByOrderByRoleAscNameAsc();

    @EntityGraph(attributePaths = "criteria")
    List<EvaluationTemplate> findByRoleAndActiveTrue(EvaluationRole role);

    @EntityGraph(attributePaths = "criteria")
    Optional<EvaluationTemplate> findFirstByRoleAndActiveTrueOrderByCreatedAtDesc(EvaluationRole role);

    List<EvaluationTemplate> findByRoleAndActiveTrueAndIdNot(EvaluationRole role, Long id);
}
