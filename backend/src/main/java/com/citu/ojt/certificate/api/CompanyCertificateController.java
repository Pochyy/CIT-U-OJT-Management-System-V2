package com.citu.ojt.certificate.api;

import com.citu.ojt.certificate.service.CertificateService;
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
@RequestMapping("/api/v1/company/certificates")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyCertificateController {

    private final CertificateService certificateService;

    public CompanyCertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping
    public ResponseEntity<List<CertificateResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(certificateService.listForCompany(principal.userId()));
    }

    @GetMapping("/eligible")
    public ResponseEntity<List<EligibleInternResponse>> eligible(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(certificateService.eligibleForCompany(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<CertificateResponse> issue(
            @Valid @RequestBody CertificateIssueRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                certificateService.issue(principal.userId(), request.applicationId()));
    }
}
