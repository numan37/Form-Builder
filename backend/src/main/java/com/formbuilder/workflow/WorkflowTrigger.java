package com.formbuilder.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.formbuilder.tenant.TenantContext;
import org.springframework.stereotype.Component;

@Component
public class WorkflowTrigger {
    private final RecordWorkflow recordWorkflow;

    public WorkflowTrigger(RecordWorkflow recordWorkflow) { this.recordWorkflow = recordWorkflow; }

    public void onRecordCreated(String tenantId, String recordId, String formId) {
        TenantContext.setTenant(tenantId);
        try {
            recordWorkflow.run(new WorkflowInput(tenantId, recordId, formId, "record.created"));
        } finally {
            TenantContext.clear();
        }
    }
}
