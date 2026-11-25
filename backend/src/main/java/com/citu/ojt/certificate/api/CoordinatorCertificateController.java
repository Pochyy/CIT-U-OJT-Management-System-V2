package com.citu.ojt.certificate.api;

import com.citu.ojt.certificate.service.CertificateService;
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
@RequestMapping("/api/v1/coordinator/certificates")
@PreAuthorize("hasRole('COORDINATOR')")
public class CoordinatorCertificateController {

    private final CertificateService certificateService;

    public CoordinatorCertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping
    public ResponseEntity<List<CertificateResponse>> list() {
        return ResponseEntity.ok(certificateService.listAll());
    }

    @GetMapping("/eligible")
    public ResponseEntity<List<EligibleInternResponse>> eligible() {
        return ResponseEntity.ok(certificateService.eligibleForCoordinator());
    }

    @PostMapping("/issue")
    public ResponseEntity<CertificateResponse> issue(
            @CurrentUser AuthPrincipal principal,
            @Valid @RequestBody CertificateIssueRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(certificateService.issueForCoordinator(principal.userId(), request.applicationId()));
    }

    @PostMapping("/bulk-issue")
    public ResponseEntity<List<CertificateResponse>> bulkIssue(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(certificateService.bulkIssueForCoordinator(principal.userId()));
    }

    @PostMapping("/{id}/revoke")
    public ResponseEntity<CertificateResponse> revoke(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CertificateRevokeRequest request
    ) {
        return ResponseEntity.ok(certificateService.revoke(id, request.reason(), principal.userId()));
    }

    @PostMapping("/{id}/reissue")
    public ResponseEntity<CertificateResponse> reissue(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CertificateRevokeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(certificateService.reissue(id, request.reason(), principal.userId()));
    }
}
