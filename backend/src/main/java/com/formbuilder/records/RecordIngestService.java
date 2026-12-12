package com.formbuilder.records;

import com.formbuilder.forms.FormService;
import com.formbuilder.forms.FormVersion;
import com.formbuilder.forms.SchemaValidator;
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

    public RecordIngestService(FormService formService, SchemaValidator schemaValidator,
                               IngestQueueService queueService) {
        this.formService = formService;
        this.schemaValidator = schemaValidator;
        this.queueService = queueService;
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

        UUID recordId = UUID.randomUUID();
        IngestMessage message = new IngestMessage(TenantContext.id(), formUuid, form.currentVersion(),
                recordId, payload, idemKey, Instant.now());
        queueService.enqueue(message);
        return new IngestResult(recordId, "QUEUED");
    }
}
