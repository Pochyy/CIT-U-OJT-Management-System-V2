package com.citu.ojt.journal.api;

import com.citu.ojt.journal.service.JournalService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/company/journals")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyJournalController {

    private final JournalService journalService;

    public CompanyJournalController(JournalService journalService) {
        this.journalService = journalService;
    }

    @GetMapping
    public ResponseEntity<List<JournalResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(journalService.listForCompany(principal.userId()));
    }

    @PostMapping("/{id}/review")
    public ResponseEntity<JournalResponse> review(
            @CurrentUser AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody JournalReviewRequest request
    ) {
        return ResponseEntity.ok(journalService.review(principal.userId(), id, request));
    }
}
