package com.formbuilder.admin;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class SupportAccessService {
    private final JdbcTemplate jdbcTemplate;

    public SupportAccessService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UUID requestAccess(UUID tenantId, String supportUserId, String reason, Instant expiresAt) {
        UUID grantId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO support_access_grants(id, tenant_id, support_user_id, reason, expires_at) VALUES (?, ?, ?, ?, ?)",
                grantId, tenantId, supportUserId, reason, java.sql.Timestamp.from(expiresAt));
        return grantId;
    }

    public void approve(UUID grantId, String approvedBy) {
        int updated = jdbcTemplate.update(
                "UPDATE support_access_grants SET approved_by = ?, approved_at = ? WHERE id = ?",
                approvedBy, java.sql.Timestamp.from(Instant.now()), grantId);
        if (updated == 0) throw new IllegalArgumentException("Support access grant not found");
    }

    public void expire(UUID grantId) {
        int updated = jdbcTemplate.update(
                "UPDATE support_access_grants SET revoked_at = ? WHERE id = ?",
                java.sql.Timestamp.from(Instant.now()), grantId);
        if (updated == 0) throw new IllegalArgumentException("Support access grant not found");
    }

    @Scheduled(fixedDelayString = "${formbuilder.support-access.expire-delay-ms:60000}")
    public void expireAutomatically() {
        jdbcTemplate.update(
                "UPDATE support_access_grants SET revoked_at = NOW() "
                        + "WHERE revoked_at IS NULL AND expires_at <= NOW()");
    }
}
