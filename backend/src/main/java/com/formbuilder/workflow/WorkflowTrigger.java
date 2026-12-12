package com.formbuilder.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.formbuilder.tenant.TenantContext;
import org.springframework.stereotype.Component;

@Component
public class WorkflowTrigger {
    private final RecordWorkflow recordWorkflow;
    private final WorkflowService workflowService;

    public WorkflowTrigger(RecordWorkflow recordWorkflow, WorkflowService workflowService) {
        this.recordWorkflow = recordWorkflow;
        this.workflowService = workflowService;
    }

    public void onRecordCreated(String tenantId, String recordId, String formId) {
        TenantContext.setTenant(tenantId);
        try {
            boolean enabledWorkflow = workflowService.list().stream().anyMatch(WorkflowDefinition::enabled);
            if (enabledWorkflow) {
                recordWorkflow.run(new WorkflowInput(tenantId, recordId, formId, "record.created"));
            }
        } finally {
            TenantContext.clear();
        }
    }
}
