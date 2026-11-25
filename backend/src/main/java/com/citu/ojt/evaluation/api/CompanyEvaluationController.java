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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/company/evaluations")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyEvaluationController {

    private final EvaluationService evaluationService;

    public CompanyEvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping
    public ResponseEntity<List<EvaluationResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(evaluationService.listForCompany(principal.userId()));
    }

    @GetMapping("/form")
    public ResponseEntity<EvaluationFormResponse> form(
            @CurrentUser AuthPrincipal principal,
            @RequestParam Long applicationId
    ) {
        return ResponseEntity.ok(evaluationService.companyForm(principal.userId(), applicationId));
    }

    @PostMapping
    public ResponseEntity<EvaluationResponse> submit(
            @CurrentUser AuthPrincipal principal,
            @RequestParam Long applicationId,
            @Valid @RequestBody EvaluationSubmitRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(evaluationService.submitCompany(principal.userId(), applicationId, request));
    }
}
