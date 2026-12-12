package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class RecordRepository {
    private final TenantDataSourceRouter router;

    public RecordRepository(TenantDataSourceRouter router) {
        this.router = router;
    }

    public void batchInsert(List<RecordRow> records, List<OutboxRow> outboxRows) {
        if (records.isEmpty()) return;
        router.dsl().transaction(configuration -> {
            DSLContext tx = org.jooq.impl.DSL.using(configuration);
            for (int i = 0; i < records.size(); i++) {
                RecordRow record = records.get(i);
                int inserted = tx.insertInto(table("records"))
                        .columns(field("id", UUID.class), field("form_id", UUID.class),
                                field("form_version", Integer.class), field("data", JSONB.class),
                                field("status", String.class), field("created_at", Timestamp.class),
                                field("idem_key", String.class))
                        .values(record.id(), record.formId(), record.formVersion(),
                                JSONB.jsonb(record.data().toString()), record.status(),
                                Timestamp.from(record.createdAt()), record.idemKey())
                        .onConflict(field("idem_key")).doNothing()
                        .execute();
                if (inserted > 0) {
                    OutboxRow outbox = outboxRows.get(i);
                    tx.insertInto(table("outbox"))
                            .columns(field("id", UUID.class), field("event_type", String.class),
                                    field("payload", JSONB.class), field("status", String.class))
                            .values(outbox.id(), outbox.eventType(), JSONB.jsonb(outbox.payload().toString()), "PENDING")
                            .execute();
                }
            }
        });
    }

    public RecordSummary findById(UUID id) {
        var row = router.dsl().select(field("id", UUID.class), field("form_id", UUID.class),
                        field("status", String.class), field("data", JSONB.class), field("created_at", Timestamp.class))
                .from(table("records")).where(field("id", UUID.class).eq(id)).fetchOne();
        if (row == null) return null;
        String title = row.value4() == null ? null : row.value4().toString();
        return new RecordSummary(row.value1(), row.value2(), row.value3(), title, row.value5().toInstant());
    }

    public List<RecordSummary> listSummaries(String cursor, int limit) {
        org.jooq.Condition condition = org.jooq.impl.DSL.trueCondition();
        if (cursor != null && !cursor.isBlank()) {
            try {
                UUID cursorId = UUID.fromString(cursor);
                condition = condition.and(field("id", UUID.class).lt(cursorId));
            } catch (IllegalArgumentException ignored) {
                throw new IllegalArgumentException("Invalid cursor");
            }
        }
        List<RecordSummary> result = new ArrayList<>();
        router.dsl().select(field("id", UUID.class), field("form_id", UUID.class),
                        field("status", String.class), field("data", JSONB.class), field("created_at", Timestamp.class))
                .from(table("records"))
                .where(condition)
                .orderBy(field("created_at").desc(), field("id").desc())
                .limit(limit)
                .fetch()
                .forEach(row -> result.add(new RecordSummary(row.value1(), row.value2(), row.value3(),
                row.value4() == null ? null : row.value4().toString(), row.value5().toInstant())));
        return result;
    }
}
