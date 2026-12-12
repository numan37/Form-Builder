package com.formbuilder.workflow;

import com.formbuilder.tenant.TenantContext;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.springframework.stereotype.Component;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Component
public class WorkflowActivities implements RecordWorkflowActivities {
    private final TenantDataSourceRouter router;

    public WorkflowActivities(TenantDataSourceRouter router) { this.router = router; }

    public void updateRecordStatus(String recordId, String status) {
        router.dsl().update(table("records")).set(field("status", String.class), status)
                .where(field("id", java.util.UUID.class).eq(java.util.UUID.fromString(recordId))).execute();
    }

    public void callWebhook(String targetUrl, String payload) {
        // Implemented by the dispatcher in the webhook increment.
    }

    public void sendEmail(String recipient, String subject, String body) {
        // Email provider integration is configured in a later increment.
    }

    public void requestApproval(String recordId, String approver) {
        // Approval task integration is configured by the Temporal worker increment.
    }
}
