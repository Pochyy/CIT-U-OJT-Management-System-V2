package com.citu.ojt.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuditRepository {

    private final JdbcTemplate jdbcTemplate;

    public AuditRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insert(
            Long actorId,
            String action,
            String entityType,
            Long entityId,
            String beforeJson,
            String afterJson
    ) {
        jdbcTemplate.update("""
                INSERT INTO audit_logs (actor_id, action, entity_type, entity_id, before_json, after_json)
                VALUES (?, ?, ?, ?, ?, ?)
                """, actorId, action, entityType, entityId, beforeJson, afterJson);
    }
}
