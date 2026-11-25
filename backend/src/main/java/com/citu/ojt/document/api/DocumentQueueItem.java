package com.citu.ojt.document.api;

public record DocumentQueueItem(
        Long id,
        String ownerType,
        Long ownerId,
        String ownerName,
        String ownerReference,
        String documentType,
        String originalName,
        String status,
        String uploadedAt,
        String reviewedAt,
        String reviewedBy,
        String remarks,
        Long sizeBytes,
        String downloadUrl
) {
}
