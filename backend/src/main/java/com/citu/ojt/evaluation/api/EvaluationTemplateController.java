package com.citu.ojt.evaluation.api;

import com.citu.ojt.evaluation.service.EvaluationTemplateService;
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
@RequestMapping("/api/v1/coordinator/evaluation-templates")
@PreAuthorize("hasRole('COORDINATOR')")
public class EvaluationTemplateController {

    private final EvaluationTemplateService templateService;

    public EvaluationTemplateController(EvaluationTemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public ResponseEntity<List<EvaluationTemplateResponse>> list() {
        return ResponseEntity.ok(templateService.list());
    }

    @PostMapping
    public ResponseEntity<EvaluationTemplateResponse> create(
            @Valid @RequestBody EvaluationTemplateRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(templateService.create(request, principal.userId()));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<EvaluationTemplateResponse> activate(
            @PathVariable Long id,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(templateService.activate(id, principal.userId()));
    }
}
