package com.citu.ojt.document.repository;

import com.citu.ojt.document.domain.DocumentOwnerType;
import com.citu.ojt.document.domain.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentTypeRepository extends JpaRepository<DocumentType, Long> {

    List<DocumentType> findByOwnerTypeAndActiveTrueOrderByIdAsc(DocumentOwnerType ownerType);

    List<DocumentType> findByOwnerTypeAndRequiredTrueAndActiveTrueOrderByIdAsc(DocumentOwnerType ownerType);

    Optional<DocumentType> findByCodeAndOwnerType(String code, DocumentOwnerType ownerType);

    List<DocumentType> findByOwnerTypeAndRequiredTrueAndActiveTrue(DocumentOwnerType ownerType);
}
