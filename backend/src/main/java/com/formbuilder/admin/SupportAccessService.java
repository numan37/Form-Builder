package com.formbuilder.admin;

import com.formbuilder.tenant.TenantContext;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.JSONB;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class SupportAccessService {
    private final TenantDataSourceRouter registryRouter;

    public SupportAccessService(TenantDataSourceRouter registryRouter) {
        this.registryRouter = registryRouter;
    }

    public UUID requestAccess(UUID tenantId, String supportUserId, String reason, Instant expiresAt) {
        UUID grantId = UUID.randomUUID();
        registryRouter.dsl().insertInto(table("support_access_grants"))
                .columns(field("id", UUID.class), field("tenant_id", UUID.class),
                        field("support_user_id", String.class), field("reason", String.class),
                        field("expires_at", java.sql.Timestamp.class))
                .values(grantId, tenantId, supportUserId, reason,
                        java.sql.Timestamp.from(expiresAt)).execute();
        return grantId;
    }

    public void approve(UUID grantId, String approvedBy) {
        int updated = registryRouter.dsl().update(table("support_access_grants"))
                .set(field("approved_by", String.class), approvedBy)
                .set(field("approved_at", java.sql.Timestamp.class), java.sql.Timestamp.from(Instant.now()))
                .where(field("id", UUID.class).eq(grantId)).execute();
        if (updated == 0) throw new IllegalArgumentException("Support access grant not found");
    }

    public void expire(UUID grantId) {
        int updated = registryRouter.dsl().update(table("support_access_grants"))
                .set(field("revoked_at", java.sql.Timestamp.class), java.sql.Timestamp.from(Instant.now()))
                .where(field("id", UUID.class).eq(grantId)).execute();
        if (updated == 0) throw new IllegalArgumentException("Support access grant not found");
    }
}
