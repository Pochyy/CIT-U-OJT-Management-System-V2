package com.citu.ojt.document.api;

public record DocumentView(
        Long id,
        String typeCode,
        String name,
        String description,
        boolean required,
        String status,
        boolean uploaded,
        String originalName,
        String mimeType,
        Long sizeBytes,
        String uploadedAt,
        String reviewedAt,
        String remarks,
        String downloadUrl
) {
}
