package com.citu.ojt.audit;

import com.citu.ojt.common.api.PageResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuditQueryService {

    private final JdbcTemplate jdbcTemplate;

    public AuditQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PageResponse<AuditEntry> search(
            String action,
            String entityType,
            Long actorId,
            LocalDate from,
            LocalDate to,
            int page,
            int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(100, size));

        StringBuilder where = new StringBuilder(" where 1 = 1");
        List<Object> params = new ArrayList<>();

        if (action != null && !action.isBlank()) {
            where.append(" and a.action = ?");
            params.add(action.trim().toUpperCase());
        }
        if (entityType != null && !entityType.isBlank()) {
            where.append(" and a.entity_type = ?");
            params.add(entityType.trim().toUpperCase());
        }
        if (actorId != null) {
            where.append(" and a.actor_id = ?");
            params.add(actorId);
        }
        if (from != null) {
            where.append(" and a.created_at >= ?");
            params.add(from.atStartOfDay());
        }
        if (to != null) {
            where.append(" and a.created_at < ?");
            params.add(to.plusDays(1).atStartOfDay());
        }

        Long total = jdbcTemplate.queryForObject(
                "select count(*) from audit_logs a" + where,
                Long.class,
                params.toArray()
        );
        long totalElements = total == null ? 0 : total;

        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(safeSize);
        pageParams.add((long) safePage * safeSize);

        List<AuditEntry> entries = jdbcTemplate.query("""
                        select a.id, a.actor_id, u.first_name, u.last_name, u.email,
                               a.action, a.entity_type, a.entity_id, a.before_json, a.after_json,
                               a.created_at
                        from audit_logs a
                        left join users u on u.id = a.actor_id
                        """ + where + " order by a.created_at desc, a.id desc limit ? offset ?",
                (rs, rowNum) -> {
                    Long actor = rs.getObject("actor_id", Long.class);
                    String firstName = rs.getString("first_name");
                    String lastName = rs.getString("last_name");
                    String name = ((firstName == null ? "" : firstName) + " "
                            + (lastName == null ? "" : lastName)).trim();
                    String email = rs.getString("email");
                    return new AuditEntry(
                            rs.getLong("id"),
                            actor,
                            name.isBlank() ? email : name,
                            email,
                            rs.getString("action"),
                            rs.getString("entity_type"),
                            rs.getObject("entity_id", Long.class),
                            rs.getString("before_json"),
                            rs.getString("after_json"),
                            rs.getTimestamp("created_at").toLocalDateTime()
                    );
                },
                pageParams.toArray()
        );

        int totalPages = (int) Math.ceil(totalElements / (double) safeSize);
        return new PageResponse<>(entries, safePage, safeSize, totalElements, totalPages);
    }
}
