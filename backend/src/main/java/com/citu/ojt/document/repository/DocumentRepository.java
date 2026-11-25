package com.citu.ojt.document.repository;

import com.citu.ojt.document.domain.Document;
import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.domain.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long>, JpaSpecificationExecutor<Document> {

    Optional<Document> findByOwnerTypeAndOwnerIdAndDocumentType_Id(
            DocumentOwnerType ownerType, Long ownerId, Long documentTypeId);

    List<Document> findByOwnerTypeAndOwnerIdOrderByDocumentType_IdAsc(
            DocumentOwnerType ownerType, Long ownerId);

    long countByOwnerTypeAndOwnerIdAndStatus(
            DocumentOwnerType ownerType, Long ownerId, DocumentStatus status);

    long countByOwnerTypeAndOwnerIdAndStatusIn(
            DocumentOwnerType ownerType, Long ownerId, List<DocumentStatus> statuses);

    long countByStatus(DocumentStatus status);
}
