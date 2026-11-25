package com.citu.ojt.completion.api;

import com.citu.ojt.completion.service.CompletionService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coordinator/students/{studentId}/completion")
@PreAuthorize("hasRole('COORDINATOR')")
public class CompletionController {

    private final CompletionService completionService;

    public CompletionController(CompletionService completionService) {
        this.completionService = completionService;
    }

    @GetMapping
    public ResponseEntity<CompletionStatusResponse> status(@PathVariable Long studentId) {
        return ResponseEntity.ok(completionService.statusForStudent(studentId));
    }

    @PostMapping("/signoff")
    public ResponseEntity<CompletionStatusResponse> signoff(
            @PathVariable Long studentId,
            @CurrentUser AuthPrincipal principal,
            @Valid @RequestBody CompletionSignoffRequest request
    ) {
        return ResponseEntity.ok(completionService.signoff(
                studentId, request, principal.userId()));
    }
}
