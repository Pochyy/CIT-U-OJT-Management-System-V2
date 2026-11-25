package com.citu.ojt.document.api;

import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.service.DocumentService;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.security.CurrentUser;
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
@RequestMapping("/api/v1/company/documents")
@PreAuthorize("hasRole('COMPANY')")
public class CompanyDocumentController {

    private final DocumentService documentService;
    private final CompanyProfileRepository companyProfileRepository;

    public CompanyDocumentController(
            DocumentService documentService,
            CompanyProfileRepository companyProfileRepository
    ) {
        this.documentService = documentService;
        this.companyProfileRepository = companyProfileRepository;
    }

    @GetMapping
    public ResponseEntity<List<DocumentView>> list(@CurrentUser AuthPrincipal principal) {
        return ResponseEntity.ok(documentService.listForOwner(
                DocumentOwnerType.COMPANY, companyId(principal)));
    }

    @PostMapping(value = "/{typeCode}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentView> upload(
            @PathVariable String typeCode,
            @RequestPart("file") MultipartFile file,
            @CurrentUser AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(documentService.upload(
                DocumentOwnerType.COMPANY,
                companyId(principal),
                typeCode,
                file,
                principal.userId()
        ));
    }

    private Long companyId(AuthPrincipal principal) {
        CompanyProfile profile = companyProfileRepository.findByUser_Id(principal.userId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Company profile was not found."));
        return profile.getId();
    }
}
