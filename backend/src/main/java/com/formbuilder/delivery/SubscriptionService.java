package com.formbuilder.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.JSONB;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class SubscriptionService {
    private final TenantDataSourceRouter router;
    private final ObjectMapper objectMapper;

    public SubscriptionService(TenantDataSourceRouter router, ObjectMapper objectMapper) {
        this.router = router;
        this.objectMapper = objectMapper;
    }

    public Subscription create(CreateSubscriptionRequest request) {
        validate(request);
        UUID id = UUID.randomUUID();
        router.dsl().insertInto(table("subscriptions"))
                .columns(field("id", UUID.class), field("target_url", String.class), field("secret", String.class),
                        field("event_types", JSONB.class), field("field_allowlist", JSONB.class), field("active", Boolean.class))
                .values(id, request.targetUrl(), request.secret(),
                        JSONB.jsonb(request.eventTypes() == null ? "[]" : request.eventTypes().toString()),
                        JSONB.jsonb(request.fieldAllowlist() == null ? "[]" : request.fieldAllowlist().toString()), true)
                .execute();
        return get(id);
    }

    public List<Subscription> list() {
        List<Subscription> result = new ArrayList<>();
        router.dsl().select(field("id", UUID.class), field("target_url", String.class), field("secret", String.class),
                        field("event_types", JSONB.class), field("field_allowlist", JSONB.class),
                        field("active", Boolean.class), field("created_at", Timestamp.class))
                .from(table("subscriptions")).fetch().forEach(row -> result.add(map(row)));
        return result;
    }

    public Subscription get(UUID id) {
        var row = router.dsl().select(field("id", UUID.class), field("target_url", String.class), field("secret", String.class),
                        field("event_types", JSONB.class), field("field_allowlist", JSONB.class),
                        field("active", Boolean.class), field("created_at", Timestamp.class))
                .from(table("subscriptions")).where(field("id", UUID.class).eq(id)).fetchOne();
        return row == null ? null : map(row);
    }

    public void update(UUID id, CreateSubscriptionRequest request) {
        validate(request);
        int updated = router.dsl().update(table("subscriptions"))
                .set(field("target_url", String.class), request.targetUrl())
                .set(field("secret", String.class), request.secret())
                .set(field("event_types", JSONB.class), JSONB.jsonb(request.eventTypes() == null ? "[]" : request.eventTypes().toString()))
                .set(field("field_allowlist", JSONB.class), JSONB.jsonb(request.fieldAllowlist() == null ? "[]" : request.fieldAllowlist().toString()))
                .where(field("id", UUID.class).eq(id)).execute();
        if (updated == 0) throw new IllegalArgumentException("Subscription not found");
    }

    private void validate(CreateSubscriptionRequest request) {
        if (request.targetUrl() == null || request.targetUrl().isBlank()) throw new IllegalArgumentException("targetUrl is required");
        if (request.secret() == null || request.secret().isBlank()) throw new IllegalArgumentException("secret is required");
        if (request.eventTypes() != null && !request.eventTypes().isArray()) {
            throw new IllegalArgumentException("eventTypes must be an array");
        }
        if (request.fieldAllowlist() != null && !request.fieldAllowlist().isArray()) {
            throw new IllegalArgumentException("fieldAllowlist must be an array");
        }
    }

    public void delete(UUID id) {
        int deleted = router.dsl().deleteFrom(table("subscriptions")).where(field("id", UUID.class).eq(id)).execute();
        if (deleted == 0) throw new IllegalArgumentException("Subscription not found");
    }

    private Subscription map(org.jooq.Record row) {
        return new Subscription(row.get(field("id", UUID.class)), row.get(field("target_url", String.class)),
                row.get(field("secret", String.class)), row.get(field("event_types", JSONB.class)).data(),
                row.get(field("field_allowlist", JSONB.class)).data(), row.get(field("active", Boolean.class)),
                row.get(field("created_at", Timestamp.class)).toInstant());
    }
}
