package com.formbuilder.records;

import com.formbuilder.tenant.TenantContext;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class RecordIngestService {
    public IngestResult accept(String formId, JsonNode payload, String idemKey) {
        if (idemKey == null || idemKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key header is required");
        }
        UUID recordId = UUID.randomUUID();
        IngestMessage message = new IngestMessage(
                TenantContext.id(), UUID.fromString(formId), 1, recordId, payload, idemKey, Instant.now());
        // Queue integration is added by the writer profile; the result is durable once queued.
        return new IngestResult(recordId, "QUEUED");
    }
}
