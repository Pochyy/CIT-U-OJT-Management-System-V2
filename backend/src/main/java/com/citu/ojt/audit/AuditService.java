package com.citu.ojt.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditRepository auditRepository;
    private final JsonMapper jsonMapper;

    public AuditService(AuditRepository auditRepository, JsonMapper jsonMapper) {
        this.auditRepository = auditRepository;
        this.jsonMapper = jsonMapper;
    }

    public void record(
            Long actorId,
            String action,
            String entityType,
            Long entityId,
            Map<String, Object> before,
            Map<String, Object> after
    ) {
        try {
            auditRepository.insert(
                    actorId,
                    action,
                    entityType,
                    entityId,
                    before == null ? null : jsonMapper.writeValueAsString(new LinkedHashMap<>(before)),
                    after == null ? null : jsonMapper.writeValueAsString(new LinkedHashMap<>(after))
            );
        } catch (RuntimeException ex) {
            // Auditing must never hide the business outcome, but it must be visible in logs.
            log.error("Failed to write audit entry action={} entity={}#{}", action, entityType, entityId, ex);
        }
    }
}
