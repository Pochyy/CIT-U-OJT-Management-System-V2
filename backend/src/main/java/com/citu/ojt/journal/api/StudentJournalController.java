package com.citu.ojt.journal.api;

import com.citu.ojt.journal.service.JournalService;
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
@RequestMapping("/api/v1/student/journals")
@PreAuthorize("hasRole('STUDENT')")
public class StudentJournalController {

    private final JournalService journalService;

    public StudentJournalController(JournalService journalService) {
        this.journalService = journalService;
    }

    @GetMapping
    public ResponseEntity<List<JournalResponse>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(journalService.listForStudent(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<JournalResponse> submit(
            @CurrentUser AuthPrincipal principal,
            @Valid @RequestBody JournalRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(journalService.submit(principal.userId(), request));
    }
}
