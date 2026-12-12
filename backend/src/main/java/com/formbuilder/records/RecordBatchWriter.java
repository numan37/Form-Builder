package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.tenant.TenantContext;
import com.formbuilder.workflow.WorkflowTrigger;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class RecordBatchWriter {
    private final RecordRepository repository;
    private final WorkflowTrigger workflowTrigger;

    public RecordBatchWriter(RecordRepository repository, WorkflowTrigger workflowTrigger) {
        this.repository = repository;
        this.workflowTrigger = workflowTrigger;
    }

    public void onMessages(List<IngestMessage> messages) {
        Map<String, List<IngestMessage>> byTenant = messages.stream()
                .collect(Collectors.groupingBy(IngestMessage::tenantId));
        for (var entry : byTenant.entrySet()) {
            TenantContext.setTenant(entry.getKey());
            try {
                List<RecordRow> records = new ArrayList<>();
                List<OutboxRow> outbox = new ArrayList<>();
                ObjectMapper mapper = new ObjectMapper();
                for (IngestMessage message : entry.getValue()) {
                    records.add(new RecordRow(message.recordId(), message.formId(), message.formVersion(),
                            message.payload(), "RECEIVED", message.receivedAt(), message.idemKey()));
                    JsonNode event = mapper.valueToTree(Map.of(
                            "eventType", "record.created",
                            "recordId", message.recordId().toString(),
                            "formId", message.formId().toString(),
                            "data", message.payload()));
                    outbox.add(new OutboxRow(message.recordId(), "record.created", event));
                }
                repository.batchInsert(records, outbox);
                for (IngestMessage message : entry.getValue()) {
                    workflowTrigger.onRecordCreated(entry.getKey(), message.recordId().toString(),
                            message.formId().toString());
                }
            } finally {
                TenantContext.clear();
            }
        }
    }
}
