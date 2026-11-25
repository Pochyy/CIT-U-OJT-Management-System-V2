package com.citu.ojt.certificate.api;

import com.citu.ojt.certificate.service.CertificateService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student/certificates")
@PreAuthorize("hasRole('STUDENT')")
public class StudentCertificateController {

    private final CertificateService certificateService;

    public StudentCertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping
    public ResponseEntity<List<CertificateResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(certificateService.listForStudent(principal.userId()));
    }
}
