package com.formbuilder.workflow;

import com.formbuilder.tenant.TenantContext;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class WorkflowTrigger {
    private final WorkflowService workflowService;
    private final ObjectProvider<WorkflowClient> workflowClientProvider;

    public WorkflowTrigger(WorkflowService workflowService,
                           ObjectProvider<WorkflowClient> workflowClientProvider) {
        this.workflowService = workflowService;
        this.workflowClientProvider = workflowClientProvider;
    }

    public void onRecordCreated(String tenantId, String recordId, String formId) {
        TenantContext.setTenant(tenantId);
        try {
            WorkflowClient client = workflowClientProvider.getIfAvailable();
            for (WorkflowDefinition definition : workflowService.list()) {
                if (!definition.enabled()) continue;
                if (client == null) {
                    throw new IllegalStateException("Temporal is required to run enabled workflows");
                }
                String workflowId = tenantId + ":" + definition.id() + ":" + recordId;
                RecordWorkflow workflow = client.newWorkflowStub(RecordWorkflow.class,
                        WorkflowOptions.newBuilder()
                                .setWorkflowId(workflowId)
                                .setTaskQueue("formbuilder-workflows")
                                .build());
                WorkflowClient.start(workflow::run,
                        new WorkflowInput(tenantId, recordId, formId, "record.created", workflowId),
                        definition.definition().toString());
            }
        } finally {
            TenantContext.clear();
        }
    }
}
