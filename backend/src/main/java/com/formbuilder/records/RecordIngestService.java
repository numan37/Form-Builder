package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;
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
        if (TenantContext.id() == null) {
            throw new IllegalStateException("Tenant context is not initialized");
        }
        UUID recordId = UUID.randomUUID();
        IngestMessage message = new IngestMessage(
                TenantContext.id(), UUID.fromString(formId), 1, recordId, payload, idemKey, Instant.now());
        // Durable queue publication and schema validation are implemented in the ingestion worker increment.
        return new IngestResult(message.recordId(), "QUEUED");
    }
}
