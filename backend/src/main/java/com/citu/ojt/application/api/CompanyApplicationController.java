package com.citu.ojt.application.api;

import com.citu.ojt.application.domain.ApplicationStatus;
import com.citu.ojt.application.service.ApplicationService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/company/applications")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyApplicationController {

    private final ApplicationService applicationService;

    public CompanyApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public ResponseEntity<List<ApplicationResponse>> list(
            @RequestParam(required = false) ApplicationStatus status,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(applicationService.listForCompany(principal.userId(), status));
    }

    @PostMapping("/{id}/decision")
    public ResponseEntity<ApplicationResponse> decide(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationDecisionRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(applicationService.decide(
                principal.userId(), id, request.status(), request.notes()));
    }
}
