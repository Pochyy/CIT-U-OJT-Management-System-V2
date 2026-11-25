package com.citu.ojt.evaluation.api;

import com.citu.ojt.evaluation.domain.Evaluation;
import com.citu.ojt.evaluation.domain.EvaluationScore;
import com.citu.ojt.evaluation.domain.EvaluationTemplate;
import com.citu.ojt.student.domain.StudentProfile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record EvaluationResponse(
        Long id,
        Long applicationId,
        Long studentId,
        String studentName,
        String studentNumber,
        String evaluatorRole,
        String templateName,
        String status,
        BigDecimal totalScore,
        String comments,
        LocalDateTime submittedAt,
        List<ScoreResponse> scores
) {

    public record ScoreResponse(
            Long criterionId,
            String label,
            BigDecimal score,
            BigDecimal maxScore,
            String comment
    ) {
    }

    public static EvaluationResponse from(Evaluation evaluation) {
        StudentProfile student = evaluation.getApplication().getStudent();
        String name = ((student.getUser().getFirstName() == null ? "" : student.getUser().getFirstName())
                + " " + (student.getUser().getLastName() == null ? "" : student.getUser().getLastName())).trim();

        return new EvaluationResponse(
                evaluation.getId(),
                evaluation.getApplication().getId(),
                student.getId(),
                name.isBlank() ? student.getStudentNumber() : name,
                student.getStudentNumber(),
                evaluation.getEvaluatorRole().name(),
                evaluation.getTemplate().getName(),
                evaluation.getStatus(),
                evaluation.getTotalScore(),
                evaluation.getComments(),
                evaluation.getSubmittedAt(),
                evaluation.getScores().stream()
                        .map(EvaluationResponse::toScore)
                        .toList()
        );
    }

    private static ScoreResponse toScore(EvaluationScore score) {
        return new ScoreResponse(
                score.getCriterion().getId(),
                score.getCriterion().getLabel(),
                score.getScore(),
                score.getCriterion().getMaxScore(),
                score.getComment()
        );
    }
}
