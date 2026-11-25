package com.citu.ojt.evaluation.api;

import com.citu.ojt.evaluation.service.EvaluationService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/coordinator/evaluations")
@PreAuthorize("hasRole('COORDINATOR')")
public class CoordinatorEvaluationController {

    private final EvaluationService evaluationService;

    public CoordinatorEvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping("/{applicationId}")
    public ResponseEntity<List<EvaluationResponse>> list(@PathVariable Long applicationId) {
        return ResponseEntity.ok(evaluationService.listForApplication(applicationId));
    }

    @GetMapping("/{applicationId}/form")
    public ResponseEntity<EvaluationFormResponse> form(@PathVariable Long applicationId) {
        return ResponseEntity.ok(evaluationService.coordinatorForm(applicationId));
    }

    @PostMapping("/{applicationId}")
    public ResponseEntity<EvaluationResponse> submit(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long applicationId,
            @Valid @RequestBody EvaluationSubmitRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(evaluationService.submitCoordinator(
                        principal.userId(), applicationId, request));
    }
}
