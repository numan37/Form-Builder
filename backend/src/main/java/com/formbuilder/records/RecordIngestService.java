package com.formbuilder.records;

import com.formbuilder.forms.FormService;
import com.formbuilder.forms.FormVersion;
import com.formbuilder.forms.SchemaValidator;
import com.formbuilder.security.FieldEncryptionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.tenant.TenantContext;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class RecordIngestService {
    private final FormService formService;
    private final SchemaValidator schemaValidator;
    private final IngestQueueService queueService;
    private final FieldEncryptionService encryptionService;

    public RecordIngestService(FormService formService, SchemaValidator schemaValidator,
                               IngestQueueService queueService, FieldEncryptionService encryptionService) {
        this.formService = formService;
        this.schemaValidator = schemaValidator;
        this.queueService = queueService;
        this.encryptionService = encryptionService;
    }

    public IngestResult accept(String formId, JsonNode payload, String idemKey) {
        if (idemKey == null || idemKey.isBlank()) throw new IllegalArgumentException("Idempotency-Key header is required");
        if (TenantContext.id() == null) throw new IllegalStateException("Tenant context is not initialized");
        UUID formUuid = UUID.fromString(formId);
        var form = formService.get(formUuid);
        if (!"PUBLISHED".equalsIgnoreCase(form.status()) || form.currentVersion() < 1) {
            throw new IllegalStateException("Form is not published");
        }
        FormVersion version = formService.getVersion(formUuid, form.currentVersion());
        SchemaValidator.ValidationResult validation = schemaValidator.validate(version.jsonSchema(), payload);
        if (!validation.valid()) throw new IllegalArgumentException("Payload validation failed: " + validation.errors());

        JsonNode storedPayload = encryptMarkedFields(version.jsonSchema(), payload, TenantContext.id());
        UUID recordId = UUID.randomUUID();
        IngestMessage message = new IngestMessage(TenantContext.id(), formUuid, form.currentVersion(),
                recordId, storedPayload, idemKey, Instant.now());
        queueService.enqueue(message);
        return new IngestResult(recordId, "QUEUED");
    }

    private JsonNode encryptMarkedFields(JsonNode schema, JsonNode payload, String tenantId) {
        if (!payload.isObject()) return payload;
        com.fasterxml.jackson.databind.node.ObjectNode encrypted = payload.deepCopy();
        JsonNode properties = schema.path("properties");
        properties.fields().forEachRemaining(field -> {
            if (field.getValue().path("x-encrypted").asBoolean(false) && payload.has(field.getKey())) {
                encrypted.put(field.getKey(), encryptionService.encrypt(tenantId,
                        payload.get(field.getKey()).toString()));
            }
        });
        return encrypted;
    }
}
