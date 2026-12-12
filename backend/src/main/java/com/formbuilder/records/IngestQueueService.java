package com.formbuilder.records;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class IngestQueueService {
    private static final String QUEUE_KEY = "formbuilder:ingest";
    private final RecordBatchWriter batchWriter;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public IngestQueueService(RecordBatchWriter batchWriter, StringRedisTemplate redis,
                               ObjectMapper objectMapper) {
        this.batchWriter = batchWriter;
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public void enqueue(IngestMessage message) {
        try {
            redis.opsForList().rightPush(QUEUE_KEY, objectMapper.writeValueAsString(message));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to enqueue ingest message", exception);
        }
    }

    @Scheduled(fixedDelayString = "${formbuilder.writer.delay-ms:100}")
    public void drain() {
        List<IngestMessage> batch = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            String json = redis.opsForList().leftPop(QUEUE_KEY);
            if (json == null) break;
            try {
                batch.add(objectMapper.readValue(json, IngestMessage.class));
            } catch (Exception exception) {
                throw new IllegalStateException("Failed to deserialize ingest message", exception);
            }
        }
        if (!batch.isEmpty()) {
            batchWriter.onMessages(batch);
        }
    }
}
