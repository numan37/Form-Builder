package com.formbuilder.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final JdbcTemplate jdbcTemplate;

    public AuditService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void log(String action, String entityType, String entityId) {
        jdbcTemplate.update(
                "INSERT INTO audit_log(action, entity_type, entity_id) VALUES (?, ?, ?)",
                action, entityType, entityId);
    }
}
