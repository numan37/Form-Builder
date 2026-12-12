package com.formbuilder.delivery;

import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.JSONB;
import org.jooq.Record3;
import org.jooq.Result;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class OutboxRepository {
    private final TenantDataSourceRouter router;

    public OutboxRepository(TenantDataSourceRouter router) {
        this.router = router;
    }

    public Result<Record3<UUID, String, JSONB>> fetchPending(int limit) {
        return router.dsl().transactionResult(configuration -> {
            var tx = org.jooq.impl.DSL.using(configuration);
            return tx.select(field("id", UUID.class), field("event_type", String.class), field("payload", JSONB.class))
                    .from(table("outbox"))
                    .where(field("status", String.class).eq("PENDING"))
                    .orderBy(field("created_at").asc())
                    .limit(limit)
                    .forUpdate()
                    .skipLocked()
                    .fetch();
        });
    }

    public void markSent(UUID outboxId) {
        router.dsl().update(table("outbox"))
                .set(field("status", String.class), "SENT")
                .set(field("sent_at", java.sql.Timestamp.class), java.sql.Timestamp.from(Instant.now()))
                .where(field("id", UUID.class).eq(outboxId))
                .execute();
    }

    public void createDelivery(UUID outboxId, UUID subscriptionId, String status, int attempts, String error) {
        router.dsl().insertInto(table("deliveries"))
                .columns(field("id", UUID.class), field("subscription_id", UUID.class),
                        field("outbox_id", UUID.class), field("status", String.class),
                        field("attempts", Integer.class), field("last_error", String.class))
                .values(UUID.randomUUID(), subscriptionId, outboxId, status, attempts, error)
                .execute();
    }

    public void markDlq(UUID outboxId) {
        router.dsl().update(table("outbox"))
                .set(field("status", String.class), "DLQ")
                .where(field("id", UUID.class).eq(outboxId))
                .execute();
    }
}
