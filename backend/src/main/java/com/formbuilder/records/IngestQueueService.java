package com.formbuilder.records;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.tenant.Tenant;
import com.formbuilder.tenant.TenantRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessage;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class IngestQueueService {
    private static final String STREAM_PREFIX = "formbuilder:ingest:";
    private static final String GROUP = "formbuilder-writers";
    private static final DefaultRedisScript<String> ENQUEUE = new DefaultRedisScript<>(
            "if redis.call('XLEN', KEYS[1]) >= tonumber(ARGV[1]) then return 'CAPACITY' end; "
                    + "return redis.call('XADD', KEYS[1], '*', 'message', ARGV[2], 'tenantId', ARGV[3])",
            String.class);
    private static final DefaultRedisScript<Long> ACK_AND_DELETE = new DefaultRedisScript<>(
            "redis.call('XACK', KEYS[1], ARGV[1], ARGV[2]); return redis.call('XDEL', KEYS[1], ARGV[2])",
            Long.class);
    private static final DefaultRedisScript<Long> DEAD_LETTER_AND_ACK = new DefaultRedisScript<>(
            "redis.call('XADD', KEYS[2], '*', 'tenantId', ARGV[3], 'message', ARGV[4], 'error', ARGV[5]); "
                    + "redis.call('XACK', KEYS[1], ARGV[1], ARGV[2]); return redis.call('XDEL', KEYS[1], ARGV[2])",
            Long.class);

    private final RecordBatchWriter batchWriter;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final TenantRegistry tenantRegistry;
    private final String consumerName = UUID.randomUUID().toString();
    private final int maxPerTenant;
    private final int maxDeliveries;
    private final Duration claimIdle;

    public IngestQueueService(RecordBatchWriter batchWriter, StringRedisTemplate redis,
                              ObjectMapper objectMapper, TenantRegistry tenantRegistry,
                              @Value("${formbuilder.writer.max-queued-per-tenant:10000}") int maxPerTenant,
                              @Value("${formbuilder.writer.max-deliveries:5}") int maxDeliveries,
                              @Value("${formbuilder.writer.claim-idle-ms:60000}") long claimIdleMillis) {
        this.batchWriter = batchWriter;
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.tenantRegistry = tenantRegistry;
        this.maxPerTenant = maxPerTenant;
        this.maxDeliveries = maxDeliveries;
        this.claimIdle = Duration.ofMillis(claimIdleMillis);
    }

    public void enqueue(IngestMessage message) {
        String stream = streamKey(message.tenantId());
        try {
            String result = redis.execute(ENQUEUE, List.of(stream), maxPerTenant,
                    objectMapper.writeValueAsString(message), message.tenantId());
            if ("CAPACITY".equals(result)) {
                throw new QueueBackpressureException("Tenant ingest queue is at capacity");
            }
            if (result == null) throw new IllegalStateException("Redis did not return an ingest stream entry ID");
            ensureGroup(stream);
        } catch (QueueBackpressureException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to enqueue ingest message", exception);
        }
    }

    @Scheduled(fixedDelayString = "${formbuilder.writer.delay-ms:100}")
    public void drain() {
        for (Tenant tenant : tenantRegistry.all()) {
            if (!"ACTIVE".equalsIgnoreCase(tenant.status())) continue;
            String stream = streamKey(tenant.id());
            if (redis.opsForStream().size(stream) == null) continue;
            ensureGroup(stream);
            reclaimPending(stream);
            List<MapRecord<String, Object, Object>> records = redis.opsForStream().read(
                    Consumer.from(GROUP, consumerName),
                    StreamReadOptions.empty().count(20),
                    org.springframework.data.redis.connection.stream.StreamOffset.create(
                            stream, ReadOffset.lastConsumed()));
            if (records != null) {
                for (MapRecord<String, Object, Object> record : records) {
                    process(stream, record);
                }
            }
        }
    }

    private void reclaimPending(String stream) {
        var pending = redis.opsForStream().pending(stream, GROUP, Range.unbounded(), 100);
        for (PendingMessage message : pending) {
            if (message.getElapsedTimeSinceLastDelivery().compareTo(claimIdle) < 0) continue;
            List<MapRecord<String, Object, Object>> claimed = redis.opsForStream().claim(
                    stream, GROUP, consumerName, claimIdle, message.getId());
            if (claimed != null) claimed.forEach(record -> process(stream, record));
        }
    }

    private void process(String stream, MapRecord<String, Object, Object> record) {
        String json = String.valueOf(record.getValue().get("message"));
        try {
            IngestMessage message = objectMapper.readValue(json, IngestMessage.class);
            batchWriter.onMessages(List.of(message));
            acknowledge(stream, record.getId());
        } catch (Exception exception) {
            PendingMessage pending = redis.opsForStream().pending(
                    stream, GROUP, Range.closed(record.getId().getValue(), record.getId().getValue()), 1)
                    .isEmpty() ? null : redis.opsForStream().pending(
                    stream, GROUP, Range.closed(record.getId().getValue(), record.getId().getValue()), 1).get(0);
            if (pending != null && pending.getTotalDeliveryCount() >= maxDeliveries) {
                redis.execute(DEAD_LETTER_AND_ACK,
                        List.of(stream, STREAM_PREFIX + "dead-letter"),
                        GROUP, record.getId().getValue(), stream.substring(STREAM_PREFIX.length()),
                        json, exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
            }
        }
    }

    private void acknowledge(String stream, RecordId id) {
        redis.execute(ACK_AND_DELETE, List.of(stream), GROUP, id.getValue());
    }

    private void ensureGroup(String stream) {
        try {
            redis.opsForStream().createGroup(stream, ReadOffset.from("0"), GROUP);
        } catch (org.springframework.data.redis.RedisSystemException exception) {
            if (exception.getMessage() == null || !exception.getMessage().contains("BUSYGROUP")) {
                throw exception;
            }
        }
    }

    private String streamKey(String tenantId) {
        return STREAM_PREFIX + tenantId;
    }

    public static class QueueBackpressureException extends RuntimeException {
        public QueueBackpressureException(String message) {
            super(message);
        }
    }
}
