package com.formbuilder.delivery;

import com.formbuilder.tenant.TenantContext;
import com.formbuilder.tenant.Tenant;
import com.formbuilder.tenant.TenantRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Component
public class OutboxDispatcher {
    private final TenantRegistry tenantRegistry;
    private final OutboxRepository outboxRepository;
    private final SubscriptionService subscriptions;
    private final WebhookSender sender;
    private final WebhookPayloadFilter payloadFilter;
    private final Counter webhookSent;
    private final Counter webhookDeadLettered;

    public OutboxDispatcher(TenantRegistry tenantRegistry, OutboxRepository outboxRepository,
                             SubscriptionService subscriptions, WebhookSender sender,
                             WebhookPayloadFilter payloadFilter, MeterRegistry meterRegistry) {
        this.tenantRegistry = tenantRegistry;
        this.outboxRepository = outboxRepository;
        this.subscriptions = subscriptions;
        this.sender = sender;
        this.payloadFilter = payloadFilter;
        this.webhookSent = Counter.builder("formbuilder.webhook.sent").register(meterRegistry);
        this.webhookDeadLettered = Counter.builder("formbuilder.webhook.dead_lettered").register(meterRegistry);
    }

    @Scheduled(fixedDelayString = "${formbuilder.dispatch.delay-ms:5000}")
    public void dispatch() {
        for (Tenant tenant : tenantRegistry.all()) {
            if (!"ACTIVE".equalsIgnoreCase(tenant.status())) continue;
            TenantContext.setTenant(tenant.id());
            try {
                var pending = outboxRepository.fetchPending(100);
                for (var row : pending) {
                    UUID outboxId = row.value1();
                    String eventType = row.value2();
                    String payload = row.value3().data();
                    boolean matched = false;
                    boolean failed = false;
                    for (Subscription subscription : subscriptions.list()) {
                        if (!subscription.active() || !payloadFilter.matchesEvent(subscription.eventTypes(), eventType)) continue;
                        matched = true;
                        Delivery delivery = new Delivery(UUID.randomUUID(), subscription.id(),
                                subscription.targetUrl(), subscription.secret(),
                                payloadFilter.applyFieldAllowlist(payload, subscription.fieldAllowlist()));
                        RuntimeException lastError = null;
                        for (int attempt = 1; attempt <= 3; attempt++) {
                            try {
                                sender.send(delivery);
                                outboxRepository.createDelivery(outboxId, subscription.id(), "SENT", attempt, null);
                                webhookSent.increment();
                                lastError = null;
                                break;
                            } catch (RuntimeException exception) {
                                lastError = exception;
                            }
                        }
                        if (lastError != null) {
                            outboxRepository.createDelivery(outboxId, subscription.id(), "DLQ", 3,
                                    lastError.getMessage());
                            webhookDeadLettered.increment();
                            failed = true;
                        }
                    }
                    if (matched && failed) outboxRepository.markDlq(outboxId);
                    else outboxRepository.markSent(outboxId);
                }
            } finally {
                TenantContext.clear();
            }
        }
    }

}
