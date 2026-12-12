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
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import java.time.Duration;
import java.util.ArrayList;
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
    private final Counter enqueued;
    private final Counter backpressured;
    private final Counter written;
    private final Counter retries;
    private final Counter deadLettered;

    public IngestQueueService(RecordBatchWriter batchWriter, StringRedisTemplate redis,
                              ObjectMapper objectMapper, TenantRegistry tenantRegistry,
                              @Value("${formbuilder.writer.max-queued-per-tenant:10000}") int maxPerTenant,
                              @Value("${formbuilder.writer.max-deliveries:5}") int maxDeliveries,
                              @Value("${formbuilder.writer.claim-idle-ms:60000}") long claimIdleMillis,
                              MeterRegistry meterRegistry) {
        this.batchWriter = batchWriter;
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.tenantRegistry = tenantRegistry;
        this.maxPerTenant = maxPerTenant;
        this.maxDeliveries = maxDeliveries;
        this.claimIdle = Duration.ofMillis(claimIdleMillis);
        this.enqueued = Counter.builder("formbuilder.ingest.enqueued").register(meterRegistry);
        this.backpressured = Counter.builder("formbuilder.ingest.backpressured").register(meterRegistry);
        this.written = Counter.builder("formbuilder.ingest.written").register(meterRegistry);
        this.retries = Counter.builder("formbuilder.ingest.retries").register(meterRegistry);
        this.deadLettered = Counter.builder("formbuilder.ingest.dead_lettered").register(meterRegistry);
    }

    public void enqueue(IngestMessage message) {
        String stream = streamKey(message.tenantId());
        try {
            String result = redis.execute(ENQUEUE, List.of(stream), Integer.toString(maxPerTenant),
                    objectMapper.writeValueAsString(message), message.tenantId());
            if ("CAPACITY".equals(result)) {
                backpressured.increment();
                throw new QueueBackpressureException("Tenant ingest queue is at capacity");
            }
            if (result == null) throw new IllegalStateException("Redis did not return an ingest stream entry ID");
            enqueued.increment();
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
            List<MapRecord<String, Object, Object>> records = new ArrayList<>();
            reclaimPending(stream, records);
            List<MapRecord<String, Object, Object>> newRecords = redis.opsForStream().read(
                    Consumer.from(GROUP, consumerName),
                    StreamReadOptions.empty().count(200),
                    org.springframework.data.redis.connection.stream.StreamOffset.create(
                            stream, ReadOffset.lastConsumed()));
            if (newRecords != null) records.addAll(newRecords);
            processBatch(stream, records);
        }
    }

    private void reclaimPending(String stream, List<MapRecord<String, Object, Object>> claimedRecords) {
        var pending = redis.opsForStream().pending(stream, GROUP, Range.unbounded(), 100);
        for (PendingMessage message : pending) {
            if (message.getElapsedTimeSinceLastDelivery().compareTo(claimIdle) < 0) continue;
            List<MapRecord<String, Object, Object>> claimed = redis.opsForStream().claim(
                    stream, GROUP, consumerName, claimIdle, message.getId());
            if (claimed != null) claimedRecords.addAll(claimed);
        }
    }

    private void processBatch(String stream, List<MapRecord<String, Object, Object>> records) {
        List<MapRecord<String, Object, Object>> validRecords = new ArrayList<>();
        List<IngestMessage> messages = new ArrayList<>();
        for (MapRecord<String, Object, Object> record : records) {
            String json = String.valueOf(record.getValue().get("message"));
            try {
                messages.add(objectMapper.readValue(json, IngestMessage.class));
                validRecords.add(record);
            } catch (Exception exception) {
                handleFailure(stream, record, json, exception);
            }
        }
        if (messages.isEmpty()) return;

        boolean written = false;
        try {
            batchWriter.onMessages(messages);
            written = true;
        } catch (Exception batchException) {
            for (int index = 0; index < messages.size(); index++) {
                MapRecord<String, Object, Object> record = validRecords.get(index);
                try {
                    batchWriter.onMessages(List.of(messages.get(index)));
                    acknowledge(stream, record.getId());
                } catch (Exception exception) {
                    handleFailure(stream, record, String.valueOf(record.getValue().get("message")), exception);
                }
            }
        }
        if (written) {
            validRecords.forEach(record -> acknowledge(stream, record.getId()));
            this.written.increment(validRecords.size());
        }
    }

    private void handleFailure(String stream, MapRecord<String, Object, Object> record,
                               String json, Exception exception) {
        var pending = redis.opsForStream().pending(
                stream, GROUP, Range.closed(record.getId().getValue(), record.getId().getValue()), 1);
        retries.increment();
        if (!pending.isEmpty() && pending.get(0).getTotalDeliveryCount() >= maxDeliveries) {
            redis.execute(DEAD_LETTER_AND_ACK,
                    List.of(stream, STREAM_PREFIX + "dead-letter"),
                    GROUP, record.getId().getValue(), stream.substring(STREAM_PREFIX.length()),
                    json, exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
            deadLettered.increment();
        }
    }

    private void acknowledge(String stream, RecordId id) {
        redis.execute(ACK_AND_DELETE, List.of(stream), GROUP, id.getValue());
    }

    private void ensureGroup(String stream) {
        try {
            redis.opsForStream().createGroup(stream, ReadOffset.from("0"), GROUP);
        } catch (RuntimeException exception) {
            Throwable cause = exception;
            while (cause != null && (cause.getMessage() == null || !cause.getMessage().contains("BUSYGROUP"))) {
                cause = cause.getCause();
            }
            if (cause == null) throw exception;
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
