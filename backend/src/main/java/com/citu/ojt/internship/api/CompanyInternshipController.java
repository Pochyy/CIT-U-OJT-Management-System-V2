package com.citu.ojt.internship.api;

import com.citu.ojt.internship.service.InternshipService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/company/internships")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyInternshipController {

    private final InternshipService internshipService;

    public CompanyInternshipController(InternshipService internshipService) {
        this.internshipService = internshipService;
    }

    @GetMapping
    public ResponseEntity<List<InternshipResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(internshipService.listForCompany(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<InternshipResponse> create(
            @Valid @RequestBody InternshipRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(internshipService.create(principal.userId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InternshipResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody InternshipRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(internshipService.update(principal.userId(), id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<InternshipResponse> changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody InternshipStatusRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(internshipService.changeStatus(principal.userId(), id, request.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @CurrentUser AuthPrincipal principal
    ) {
        internshipService.delete(principal.userId(), id);
        return ResponseEntity.noContent().build();
    }
}
