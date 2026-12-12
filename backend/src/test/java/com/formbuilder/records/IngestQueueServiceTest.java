package com.formbuilder.records;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.tenant.Tenant;
import com.formbuilder.tenant.TenantRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class IngestQueueServiceTest {
    @Container
    private static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    private LettuceConnectionFactory connectionFactory;

    @AfterEach
    void closeConnection() {
        if (connectionFactory != null) connectionFactory.destroy();
    }

    @Test
    void retainsFailedMessagesUntilWriterSucceedsAndThenAcknowledges() throws Exception {
        var redis = redisTemplate();
        String tenantId = UUID.randomUUID().toString();
        TenantRegistry registry = registry(tenantId);
        AtomicInteger calls = new AtomicInteger();
        RecordBatchWriter writer = writer(messages -> {
            if (calls.getAndIncrement() == 0) throw new IllegalStateException("temporary writer failure");
        });

        service(writer, redis, registry, 20, 5).enqueue(message(tenantId));
        service(writer, redis, registry, 20, 5).drain();
        String stream = "formbuilder:ingest:" + tenantId;
        assertEquals(1, redis.opsForStream().pending(stream, "formbuilder-writers",
                org.springframework.data.domain.Range.unbounded(), 100).size());

        Thread.sleep(60);
        service(writer, redis, registry, 20, 5).drain();

        assertEquals(0, redis.opsForStream().size(stream));
        assertEquals(2, calls.get());
    }

    @Test
    void movesPoisonMessagesToDeadLetterAfterRetryLimit() {
        var redis = redisTemplate();
        String tenantId = UUID.randomUUID().toString();
        RecordBatchWriter writer = writer(messages -> { throw new IllegalArgumentException("bad message"); });

        service(writer, redis, registry(tenantId), 20, 1).enqueue(message(tenantId));
        service(writer, redis, registry(tenantId), 20, 1).drain();

        assertEquals(0, redis.opsForStream().size("formbuilder:ingest:" + tenantId));
        assertEquals(1, redis.opsForStream().size("formbuilder:ingest:dead-letter"));
    }

    @Test
    void appliesPerTenantBackpressure() {
        var redis = redisTemplate();
        String tenantId = UUID.randomUUID().toString();
        var service = service(writer(messages -> {}), redis, registry(tenantId), 1, 5);
        service.enqueue(message(tenantId));
        assertThrows(IngestQueueService.QueueBackpressureException.class,
                () -> service.enqueue(message(tenantId)));
    }

    private IngestQueueService service(RecordBatchWriter writer, StringRedisTemplate redis,
                                       TenantRegistry registry, int maxQueued, int maxDeliveries) {
        return new IngestQueueService(writer, redis, new ObjectMapper(), registry,
                maxQueued, maxDeliveries, 20);
    }

    private StringRedisTemplate redisTemplate() {
        connectionFactory = new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
        connectionFactory.afterPropertiesSet();
        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        template.afterPropertiesSet();
        return template;
    }

    private TenantRegistry registry(String tenantId) {
        Tenant tenant = new Tenant(tenantId, "Tenant", "localhost:5432", "tenant_db", "us-east-1",
                "key", "standard", "ACTIVE");
        return new TenantRegistry() {
            @Override public Tenant get(String id) { return tenant; }
            @Override public List<Tenant> all() { return List.of(tenant); }
        };
    }

    private RecordBatchWriter writer(java.util.function.Consumer<List<IngestMessage>> writer) {
        return new RecordBatchWriter(null, null) {
            @Override public void onMessages(List<IngestMessage> messages) { writer.accept(messages); }
        };
    }

    private IngestMessage message(String tenantId) {
        return new IngestMessage(tenantId, UUID.randomUUID(), 1, UUID.randomUUID(),
                new ObjectMapper().createObjectNode().put("email", "person@example.test"),
                UUID.randomUUID().toString(), Instant.now());
    }
}
