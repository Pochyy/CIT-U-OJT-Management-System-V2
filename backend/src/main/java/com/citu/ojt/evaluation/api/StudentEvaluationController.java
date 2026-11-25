package com.citu.ojt.evaluation.api;

import com.citu.ojt.evaluation.service.EvaluationService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student/evaluations")
@PreAuthorize("hasRole('STUDENT')")
public class StudentEvaluationController {

    private final EvaluationService evaluationService;

    public StudentEvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping
    public ResponseEntity<List<EvaluationResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(evaluationService.listForStudent(principal.userId()));
    }

    @GetMapping("/form")
    public ResponseEntity<EvaluationFormResponse> form(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(evaluationService.studentForm(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<EvaluationResponse> submit(
            @CurrentUser AuthPrincipal principal,
            @Valid @RequestBody EvaluationSubmitRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(evaluationService.submitStudent(principal.userId(), request));
    }
}
