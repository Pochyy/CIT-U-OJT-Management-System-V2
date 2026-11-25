package com.citu.ojt.supervisor.api;

import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import com.citu.ojt.supervisor.service.CompanySupervisorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/company/supervisors")
@PreAuthorize("hasRole('COMPANY')")
public class CompanySupervisorController {

    private final CompanySupervisorService supervisorService;

    public CompanySupervisorController(CompanySupervisorService supervisorService) {
        this.supervisorService = supervisorService;
    }

    @GetMapping
    public ResponseEntity<List<CompanySupervisorResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(supervisorService.list(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<CompanySupervisorResponse> create(
            @CurrentUser AuthPrincipal principal,
            @Valid @RequestBody CompanySupervisorRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supervisorService.create(principal.userId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompanySupervisorResponse> update(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CompanySupervisorRequest request
    ) {
        return ResponseEntity.ok(supervisorService.update(principal.userId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id
    ) {
        supervisorService.delete(principal.userId(), id);
        return ResponseEntity.noContent().build();
    }
}
