package com.citu.ojt.coordinator.api;

import com.citu.ojt.common.api.PageResponse;
import com.citu.ojt.coordinator.service.CoordinatorDirectoryService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import com.citu.ojt.user.domain.UserStatus;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coordinator/companies")
@PreAuthorize("hasRole('COORDINATOR')")
public class CoordinatorCompanyController {

    private final CoordinatorDirectoryService directoryService;

    public CoordinatorCompanyController(CoordinatorDirectoryService directoryService) {
        this.directoryService = directoryService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<CoordinatorCompanyRow>> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String verification,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(directoryService.listCompanies(q, status, verification, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CoordinatorCompanyDetail> get(@PathVariable Long id) {
        return ResponseEntity.ok(directoryService.getCompany(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<CoordinatorCompanyRow> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody CoordinatorStatusRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(directoryService.updateCompanyStatus(id, request, principal.userId()));
    }

    @PatchMapping("/{id}/verification")
    public ResponseEntity<CoordinatorCompanyRow> updateVerification(
            @PathVariable Long id,
            @Valid @RequestBody CoordinatorVerificationRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(directoryService.updateCompanyVerification(
                id, request, principal.userId()));
    }

    @PatchMapping("/{id}/moa")
    public ResponseEntity<CoordinatorCompanyRow> updateMoa(
            @PathVariable Long id,
            @Valid @RequestBody CoordinatorMoaRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(directoryService.updateCompanyMoa(id, request, principal.userId()));
    }
}
