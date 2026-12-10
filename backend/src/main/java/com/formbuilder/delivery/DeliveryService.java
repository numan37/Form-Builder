package com.formbuilder.delivery;

import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.JSONB;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class DeliveryService {
    private final TenantDataSourceRouter router;
    private final SubscriptionService subscriptions;
    private final WebhookSender sender;

    public DeliveryService(TenantDataSourceRouter router, SubscriptionService subscriptions, WebhookSender sender) {
        this.router = router;
        this.subscriptions = subscriptions;
        this.sender = sender;
    }

    public List<DeliveryRecord> list() {
        List<DeliveryRecord> result = new ArrayList<>();
        router.dsl().select(field("id", UUID.class), field("subscription_id", UUID.class),
                        field("status", String.class), field("attempts", Integer.class),
                        field("last_error", String.class), field("created_at", Timestamp.class))
                .from(table("deliveries")).orderBy(field("created_at").desc()).fetch()
                .forEach(row -> result.add(new DeliveryRecord(row.value1(), row.value2(), row.value3(),
                        row.value4(), row.value5(), row.value6().toInstant())));
        return result;
    }

    public void replay(UUID deliveryId) {
        var row = router.dsl().select(field("subscription_id", UUID.class), field("outbox_id", UUID.class))
                .from(table("deliveries")).where(field("id", UUID.class).eq(deliveryId)).fetchOne();
        if (row == null) throw new IllegalArgumentException("Delivery not found");
        Subscription subscription = subscriptions.get(row.value1());
        if (subscription == null) throw new IllegalArgumentException("Subscription not found");
        var outbox = router.dsl().select(field("payload", JSONB.class)).from(table("outbox"))
                .where(field("id", UUID.class).eq(row.value2())).fetchOne();
        if (outbox == null) throw new IllegalArgumentException("Outbox event not found");
        sender.send(new Delivery(deliveryId, subscription.id(), subscription.targetUrl(), subscription.secret(), outbox.value1().data()));
        router.dsl().update(table("deliveries")).set(field("status", String.class), "SENT")
                .set(field("delivered_at", Timestamp.class), Timestamp.from(Instant.now()))
                .where(field("id", UUID.class).eq(deliveryId)).execute();
    }

    public record DeliveryRecord(UUID id, UUID subscriptionId, String status, int attempts,
                                 String lastError, Instant createdAt) {}
}
