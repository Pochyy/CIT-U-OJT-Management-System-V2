package com.citu.ojt.term.api;

import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import com.citu.ojt.term.service.AcademicTermService;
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
@RequestMapping("/api/v1/coordinator/terms")
@PreAuthorize("hasRole('COORDINATOR')")
public class AcademicTermController {

    private final AcademicTermService termService;

    public AcademicTermController(AcademicTermService termService) {
        this.termService = termService;
    }

    @GetMapping
    public ResponseEntity<List<AcademicTermResponse>> list() {
        return ResponseEntity.ok(termService.list());
    }

    @PostMapping
    public ResponseEntity<AcademicTermResponse> create(
            @Valid @RequestBody AcademicTermRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(termService.create(request, principal.userId()));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<AcademicTermResponse> activate(
            @PathVariable Long id,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(termService.activate(id, principal.userId()));
    }
}
