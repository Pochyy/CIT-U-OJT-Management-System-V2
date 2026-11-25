package com.citu.ojt.application.api;

import com.citu.ojt.application.service.ApplicationService;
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
@RequestMapping("/api/v1/student/applications")
@PreAuthorize("hasRole('STUDENT')")
public class StudentApplicationController {

    private final ApplicationService applicationService;

    public StudentApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public ResponseEntity<List<StudentApplicationResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(applicationService.listForStudent(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<StudentApplicationResponse> apply(
            @Valid @RequestBody ApplicationCreateRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.apply(principal.userId(), request));
    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<StudentApplicationResponse> withdraw(
            @PathVariable Long id,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(applicationService.withdraw(principal.userId(), id));
    }
}
