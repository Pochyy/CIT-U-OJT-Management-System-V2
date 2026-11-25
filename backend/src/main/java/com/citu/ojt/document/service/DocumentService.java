package com.citu.ojt.document.service;

import com.citu.ojt.audit.AuditService;
import com.citu.ojt.common.error.ApiException;
import com.citu.ojt.company.domain.CompanyProfile;
import com.citu.ojt.company.repository.CompanyProfileRepository;
import com.citu.ojt.document.api.DocumentQueueItem;
import com.citu.ojt.document.api.DocumentView;
import com.citu.ojt.document.domain.Document;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.domain.DocumentStatus;
import com.citu.ojt.document.domain.DocumentType;
import com.citu.ojt.document.repository.DocumentRepository;
import com.citu.ojt.document.repository.DocumentTypeRepository;
import com.citu.ojt.security.AuthPrincipal;
import com.citu.ojt.storage.StorageService;
import com.citu.ojt.student.domain.StudentProfile;
import com.citu.ojt.student.repository.StudentProfileRepository;
import com.citu.ojt.user.domain.Role;
import com.citu.ojt.user.domain.User;
import com.citu.ojt.user.domain.UserStatus;
import com.citu.ojt.user.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DocumentService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

    private final DocumentTypeRepository documentTypeRepository;
    private final DocumentRepository documentRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;
    private final StorageService storageService;
    private final AuditService auditService;
    private final Clock clock;

    public DocumentService(
            DocumentTypeRepository documentTypeRepository,
            DocumentRepository documentRepository,
            StudentProfileRepository studentProfileRepository,
            CompanyProfileRepository companyProfileRepository,
            UserRepository userRepository,
            StorageService storageService,
            AuditService auditService,
            Clock clock
    ) {
        this.documentTypeRepository = documentTypeRepository;
        this.documentRepository = documentRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DocumentView> listForOwner(DocumentOwnerType ownerType, Long ownerId) {
        requireOwner(ownerType, ownerId);

        List<DocumentType> types = documentTypeRepository
                .findByOwnerTypeAndActiveTrueOrderByIdAsc(ownerType);
        Map<Long, Document> byType = documentRepository
                .findByOwnerTypeAndOwnerIdOrderByDocumentType_IdAsc(ownerType, ownerId)
                .stream()
                .collect(Collectors.toMap(doc -> doc.getDocumentType().getId(), Function.identity()));

        return types.stream()
                .map(type -> toView(type, byType.get(type.getId())))
                .toList();
    }

    @Transactional
    public DocumentView upload(
            DocumentOwnerType ownerType,
            Long ownerId,
            String typeCode,
            MultipartFile file,
            Long actorUserId
    ) {
        requireOwner(ownerType, ownerId);

        DocumentType type = documentTypeRepository
                .findByCodeAndOwnerType(typeCode.trim().toUpperCase(Locale.ENGLISH), ownerType)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "DOCUMENT_TYPE_NOT_FOUND", "Unknown document type."));

        DocumentFileValidator.ValidatedFile validated = DocumentFileValidator.validate(file);

        Document document = documentRepository
                .findByOwnerTypeAndOwnerIdAndDocumentType_Id(ownerType, ownerId, type.getId())
                .orElseGet(Document::new);

        String previousKey = document.getStorageKey();
        String previousStatus = document.getId() == null || document.getStatus() == null
                ? null
                : document.getStatus().name();

        StorageService.StoredObject stored = storageService.store(
                validated.content(), validated.originalName(), validated.contentType());

        document.setOwnerType(ownerType);
        document.setOwnerId(ownerId);
        document.setDocumentType(type);
        document.setStorageKey(stored.key());
        document.setOriginalName(validated.originalName());
        document.setMimeType(validated.contentType());
        document.setSizeBytes(stored.size());
        document.setChecksum(stored.checksum());
        document.setStatus(DocumentStatus.PENDING);
        document.setReviewedBy(null);
        document.setReviewedAt(null);
        document.setRemarks(null);

        try {
            document = documentRepository.save(document);
        } catch (RuntimeException ex) {
            storageService.delete(stored.key());
            throw ex;
        }

        if (previousKey != null && !previousKey.equals(stored.key())) {
            storageService.delete(previousKey);
        }

        recomputeOwnerStatus(ownerType, ownerId);

        Map<String, Object> before = previousStatus == null ? null : Map.of("status", previousStatus);
        Map<String, Object> after = Map.of(
                "status", DocumentStatus.PENDING.name(),
                "documentType", type.getCode(),
                "originalName", validated.originalName()
        );
        auditService.record(actorUserId, "DOCUMENT_UPLOAD", "DOCUMENT", document.getId(), before, after);

        return toView(type, document);
    }

    @Transactional(readOnly = true)
    public List<DocumentQueueItem> queue(DocumentStatus status, DocumentOwnerType ownerType) {
        Specification<Document> specification = (root, query, cb) -> cb.conjunction();
        if (status != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (ownerType != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("ownerType"), ownerType));
        }

        return documentRepository
                .findAll(specification, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(this::toQueueItem)
                .toList();
    }

    @Transactional
    public DocumentQueueItem review(
            Long documentId,
            DocumentStatus decision,
            String remarks,
            Long reviewerUserId
    ) {
        if (decision != DocumentStatus.VERIFIED && decision != DocumentStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REVIEW_STATUS",
                    "Review status must be VERIFIED or REJECTED.");
        }

        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND", "Document was not found."));

        if (document.getStorageKey() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "DOCUMENT_NOT_UPLOADED",
                    "This document has not been uploaded yet.");
        }

        DocumentStatus previous = document.getStatus();
        String previousRemarks = document.getRemarks();

        User reviewer = userRepository.findById(reviewerUserId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "REVIEWER_NOT_FOUND", "Reviewer account was not found."));

        document.setStatus(decision);
        document.setReviewedBy(reviewer);
        document.setReviewedAt(LocalDateTime.now(clock));
        document.setRemarks(remarks == null || remarks.isBlank() ? null : remarks.trim());
        document = documentRepository.save(document);

        recomputeOwnerStatus(document.getOwnerType(), document.getOwnerId());

        Map<String, Object> before = new HashMap<>();
        before.put("status", previous == null ? "" : previous.name());
        before.put("remarks", previousRemarks == null ? "" : previousRemarks);

        Map<String, Object> after = new HashMap<>();
        after.put("status", decision.name());
        after.put("remarks", document.getRemarks() == null ? "" : document.getRemarks());

        auditService.record(reviewerUserId, "DOCUMENT_REVIEW", "DOCUMENT", document.getId(), before, after);

        return toQueueItem(document);
    }

    @Transactional(readOnly = true)
    public DownloadedFile download(Long documentId, AuthPrincipal principal) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND", "Document was not found."));

        authorizeDownload(document, principal);

        if (document.getStorageKey() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "DOCUMENT_NOT_UPLOADED",
                    "This document has not been uploaded yet.");
        }

        InputStream stream;
        try {
            stream = storageService.open(document.getStorageKey());
        } catch (RuntimeException ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", "Stored file was not found.");
        }

        return new DownloadedFile(
                stream,
                document.getOriginalName(),
                document.getMimeType() == null ? "application/octet-stream" : document.getMimeType(),
                document.getSizeBytes() == null ? -1 : document.getSizeBytes()
        );
    }

    private void authorizeDownload(Document document, AuthPrincipal principal) {
        if (principal == null) {
            throw forbidden();
        }
        if (principal.role() == Role.COORDINATOR || principal.role() == Role.ADMIN) {
            return;
        }
        if (principal.role() == Role.STUDENT && document.getOwnerType() == DocumentOwnerType.STUDENT) {
            studentProfileRepository.findByUser_Id(principal.userId())
                    .filter(profile -> profile.getId().equals(document.getOwnerId()))
                    .orElseThrow(this::forbidden);
            return;
        }
        if (principal.role() == Role.COMPANY && document.getOwnerType() == DocumentOwnerType.COMPANY) {
            companyProfileRepository.findByUser_Id(principal.userId())
                    .filter(profile -> profile.getId().equals(document.getOwnerId()))
                    .orElseThrow(this::forbidden);
            return;
        }
        throw forbidden();
    }

    private void recomputeOwnerStatus(DocumentOwnerType ownerType, Long ownerId) {
        List<DocumentType> required = documentTypeRepository
                .findByOwnerTypeAndRequiredTrueAndActiveTrue(ownerType);
        Map<Long, DocumentStatus> statuses = documentRepository
                .findByOwnerTypeAndOwnerIdOrderByDocumentType_IdAsc(ownerType, ownerId)
                .stream()
                .collect(Collectors.toMap(
                        doc -> doc.getDocumentType().getId(),
                        Document::getStatus,
                        (left, right) -> right
                ));

        boolean allVerified = required.stream()
                .allMatch(type -> statuses.get(type.getId()) == DocumentStatus.VERIFIED);
        boolean hasRejected = required.stream()
                .anyMatch(type -> statuses.get(type.getId()) == DocumentStatus.REJECTED);

        String verification = hasRejected ? "REJECTED" : allVerified ? "VERIFIED" : "PENDING";
        LocalDateTime now = LocalDateTime.now(clock);

        if (ownerType == DocumentOwnerType.STUDENT) {
            StudentProfile profile = studentProfileRepository.findById(ownerId)
                    .orElseThrow(() -> notFoundOwner());
            profile.setVerificationStatus(verification);
            profile.setVerifiedAt("VERIFIED".equals(verification) ? now : null);
            studentProfileRepository.save(profile);
            syncUserStatus(profile.getUser(), verification);
        } else {
            CompanyProfile profile = companyProfileRepository.findById(ownerId)
                    .orElseThrow(() -> notFoundOwner());
            profile.setVerificationStatus(verification);
            profile.setVerifiedAt("VERIFIED".equals(verification) ? now : null);
            companyProfileRepository.save(profile);
            syncUserStatus(profile.getUser(), verification);
        }
    }

    private void syncUserStatus(User user, String verification) {
        if (user.getStatus() == UserStatus.SUSPENDED || user.getStatus() == UserStatus.INACTIVE) {
            return;
        }
        user.setStatus("VERIFIED".equals(verification) ? UserStatus.ACTIVE : UserStatus.PENDING_VERIFICATION);
        userRepository.save(user);
    }

    private DocumentView toView(DocumentType type, Document document) {
        if (document == null) {
            return new DocumentView(
                    null, type.getCode(), type.getName(), type.getDescription(), type.isRequired(),
                    DocumentStatus.PENDING.name(), false, null, null, null, null, null, null, null
            );
        }

        return new DocumentView(
                document.getId(),
                type.getCode(),
                type.getName(),
                type.getDescription(),
                type.isRequired(),
                document.getStatus().name(),
                true,
                document.getOriginalName(),
                document.getMimeType(),
                document.getSizeBytes(),
                document.getUpdatedAt() == null ? null : document.getUpdatedAt().format(DATE_FMT),
                document.getReviewedAt() == null ? null : document.getReviewedAt().format(DATE_FMT),
                document.getRemarks(),
                "/api/v1/documents/" + document.getId() + "/download"
        );
    }

    private DocumentQueueItem toQueueItem(Document document) {
        OwnerInfo owner = ownerInfo(document.getOwnerType(), document.getOwnerId());
        return new DocumentQueueItem(
                document.getId(),
                document.getOwnerType().name(),
                document.getOwnerId(),
                owner.name(),
                owner.reference(),
                document.getDocumentType().getName(),
                document.getOriginalName(),
                document.getStatus().name(),
                document.getUpdatedAt() == null ? null : document.getUpdatedAt().format(DATE_FMT),
                document.getReviewedAt() == null ? null : document.getReviewedAt().format(DATE_FMT),
                document.getReviewedBy() == null ? null : displayName(document.getReviewedBy()),
                document.getRemarks(),
                document.getSizeBytes(),
                "/api/v1/documents/" + document.getId() + "/download"
        );
    }

    private OwnerInfo ownerInfo(DocumentOwnerType ownerType, Long ownerId) {
        if (ownerType == DocumentOwnerType.STUDENT) {
            StudentProfile profile = studentProfileRepository.findById(ownerId)
                    .orElseThrow(this::notFoundOwner);
            return new OwnerInfo(displayName(profile.getUser()), profile.getStudentNumber());
        }
        CompanyProfile profile = companyProfileRepository.findById(ownerId)
                .orElseThrow(this::notFoundOwner);
        return new OwnerInfo(profile.getCompanyName(), profile.getUser().getEmail());
    }

    private void requireOwner(DocumentOwnerType ownerType, Long ownerId) {
        boolean exists = ownerType == DocumentOwnerType.STUDENT
                ? studentProfileRepository.existsById(ownerId)
                : companyProfileRepository.existsById(ownerId);
        if (!exists) {
            throw notFoundOwner();
        }
    }

    private String displayName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isBlank() ? (user.getEmail() == null ? "User #" + user.getId() : user.getEmail()) : name;
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this document.");
    }

    private ApiException notFoundOwner() {
        return new ApiException(HttpStatus.NOT_FOUND, "OWNER_NOT_FOUND", "Document owner was not found.");
    }

    private record OwnerInfo(String name, String reference) {
    }
}
