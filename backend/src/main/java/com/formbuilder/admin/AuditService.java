package com.formbuilder.admin;

import com.formbuilder.tenant.TenantDataSourceRouter;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class AuditService {
    private final TenantDataSourceRouter router;

    public AuditService(TenantDataSourceRouter router) {
        this.router = router;
    }

    public void log(String action, String entityType, String entityId) {
        router.dsl().insertInto(table("audit_log"))
                .columns(field("action", String.class), field("entity_type", String.class), field("entity_id", String.class))
                .values(action, entityType, entityId).execute();
    }

    public List<AuditEntry> list() {
        List<AuditEntry> entries = new ArrayList<>();
        router.dsl().select(field("id", UUID.class), field("action", String.class),
                        field("entity_type", String.class), field("entity_id", String.class),
                        field("created_at", Timestamp.class))
                .from(table("audit_log")).orderBy(field("created_at").desc()).fetch()
                .forEach(row -> entries.add(new AuditEntry(row.value1(), row.value2(), row.value3(),
                        row.value4(), row.value5().toInstant())));
        return entries;
    }

    public record AuditEntry(UUID id, String action, String entityType, String entityId, Instant createdAt) {}
}
