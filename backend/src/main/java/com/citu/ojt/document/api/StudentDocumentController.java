package com.citu.ojt.document.api;

import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student/documents")
@PreAuthorize("hasRole('STUDENT')")
public class StudentDocumentController {

    private final DocumentService documentService;
    private final StudentProfileRepository studentProfileRepository;

    public StudentDocumentController(
            DocumentService documentService,
            StudentProfileRepository studentProfileRepository
    ) {
        this.documentService = documentService;
        this.studentProfileRepository = studentProfileRepository;
    }

    @GetMapping
    public ResponseEntity<List<DocumentView>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(documentService.listForOwner(DocumentOwnerType.STUDENT, studentId(principal)));
    }

    @PostMapping(value = "/{typeCode}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentView> upload(
            @PathVariable String typeCode,
            @RequestPart("file") MultipartFile file,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(documentService.upload(
                DocumentOwnerType.STUDENT,
                studentId(principal),
                typeCode,
                file,
                principal.userId()
        ));
    }

    private Long studentId(AuthPrincipal principal) {
        StudentProfile profile = studentProfileRepository.findByUser_Id(principal.userId())
                .orElseThrow(() -> new com.citu.ojt.common.error.ApiException(
                        HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Student profile was not found."));
        return profile.getId();
    }
}
