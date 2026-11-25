package com.citu.ojt.audit;

import java.time.LocalDateTime;

public record AuditEntry(
        Long id,
        Long actorId,
        String actorName,
        String actorEmail,
        String action,
        String entityType,
        Long entityId,
        String beforeJson,
        String afterJson,
        LocalDateTime createdAt
) {
}
