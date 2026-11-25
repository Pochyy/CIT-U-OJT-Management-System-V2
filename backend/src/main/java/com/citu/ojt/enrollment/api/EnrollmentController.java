package com.citu.ojt.enrollment.api;

import com.citu.ojt.enrollment.service.EnrollmentService;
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
@RequestMapping("/api/v1/coordinator/terms/{termId}/enrollments")
@PreAuthorize("hasRole('COORDINATOR')")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    public ResponseEntity<List<EnrollmentResponse>> list(@PathVariable Long termId) {
        return ResponseEntity.ok(enrollmentService.listForTerm(termId));
    }

    @PostMapping
    public ResponseEntity<EnrollmentResponse> enroll(
            @PathVariable Long termId,
            @Valid @RequestBody EnrollmentRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(enrollmentService.enroll(termId, request, principal.userId()));
    }
}
