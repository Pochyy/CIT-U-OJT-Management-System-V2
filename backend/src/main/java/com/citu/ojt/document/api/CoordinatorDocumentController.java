package com.citu.ojt.document.api;

import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.domain.DocumentStatus;
import com.citu.ojt.document.service.DocumentService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/coordinator/documents")
@PreAuthorize("hasRole('COORDINATOR')")
public class CoordinatorDocumentController {

    private final DocumentService documentService;

    public CoordinatorDocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public ResponseEntity<List<DocumentQueueItem>> queue(
            @RequestParam(required = false) DocumentStatus status,
            @RequestParam(required = false) DocumentOwnerType ownerType
    ) {
        return ResponseEntity.ok(documentService.queue(status, ownerType));
    }

    @PostMapping("/{id}/review")
    public ResponseEntity<DocumentQueueItem> review(
            @PathVariable Long id,
            @Valid @RequestBody ReviewDocumentRequest request,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.ok(documentService.review(
                id,
                request.status(),
                request.remarks(),
                principal.userId()
        ));
    }
}
