package com.formbuilder.delivery;

import com.formbuilder.tenant.TenantContext;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.JSONB;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Component
public class OutboxDispatcher {
    private final TenantDataSourceRouter router;
    private final SubscriptionService subscriptions;
    private final WebhookSender sender;

    public OutboxDispatcher(TenantDataSourceRouter router, SubscriptionService subscriptions, WebhookSender sender) {
        this.router = router;
        this.subscriptions = subscriptions;
        this.sender = sender;
    }

    @Scheduled(fixedDelayString = "${formbuilder.dispatch.delay-ms:5000}")
    public void dispatch() {
        String tenantId = TenantContext.id();
        if (tenantId == null) return;
        var pending = router.dsl().select(field("id", UUID.class), field("event_type", String.class),
                        field("payload", JSONB.class)).from(table("outbox"))
                .where(field("status", String.class).eq("PENDING"))
                .forUpdate().skipLocked().limit(100).fetch();
        for (var row : pending) {
            UUID outboxId = row.value1();
            String payload = row.value3().data();
            for (Subscription subscription : subscriptions.list()) {
                if (!subscription.active()) continue;
                Delivery delivery = new Delivery(UUID.randomUUID(), subscription.id(), subscription.targetUrl(),
                        subscription.secret(), payload);
                try {
                    sender.send(delivery);
                } catch (RuntimeException exception) {
                    continue;
                }
            }
            router.dsl().update(table("outbox")).set(field("status", String.class), "SENT")
                    .set(field("sent_at", java.sql.Timestamp.class), java.sql.Timestamp.from(java.time.Instant.now()))
                    .where(field("id", UUID.class).eq(outboxId)).execute();
        }
    }
}
