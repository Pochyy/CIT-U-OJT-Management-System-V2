package com.citu.ojt.document.api;

import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.document.service.DownloadedFile;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentDownloadController {

    private final DocumentService documentService;

    public DocumentDownloadController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<InputStreamResource> download(
            @PathVariable Long id,
            @CurrentUser AuthPrincipal principal
    ) {
        DownloadedFile file = documentService.download(id, principal);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.filename(), StandardCharsets.UTF_8)
                .build();

        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString());

        if (file.size() >= 0) {
            builder.contentLength(file.size());
        }

        return builder.body(new InputStreamResource(file.stream()));
    }
}
