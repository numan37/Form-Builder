package com.formbuilder.workflow;

import com.formbuilder.tenant.TenantDataSourceRouter;
import io.temporal.client.WorkflowClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
@ConditionalOnProperty(prefix = "formbuilder.temporal", name = "enabled", havingValue = "true")
public class WorkflowApprovalService {
    private final TenantDataSourceRouter router;
    private final WorkflowClient workflowClient;

    public WorkflowApprovalService(TenantDataSourceRouter router, WorkflowClient workflowClient) {
        this.router = router;
        this.workflowClient = workflowClient;
    }

    public List<Approval> list() {
        List<Approval> result = new ArrayList<>();
        router.dsl().select(field("workflow_id", String.class), field("record_id", java.util.UUID.class),
                        field("approver", String.class), field("status", String.class),
                        field("created_at", Timestamp.class))
                .from(table("workflow_approvals"))
                .where(field("status", String.class).eq("PENDING"))
                .orderBy(field("created_at").asc())
                .fetch()
                .forEach(row -> result.add(new Approval(row.value1(), row.value2(), row.value3(),
                        row.value4(), row.value5().toInstant())));
        return result;
    }

    public void decide(String workflowId, String decision) {
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new IllegalArgumentException("Decision must be APPROVED or REJECTED");
        }
        var db = router.dsl();
        int updated = db.update(table("workflow_approvals"))
                .set(field("status", String.class), decision)
                .set(field("decided_at", Timestamp.class), Timestamp.from(Instant.now()))
                .where(field("workflow_id", String.class).eq(workflowId)
                        .and(field("status", String.class).eq("PENDING")))
                .execute();
        if (updated == 0) {
            String existing = db.select(field("status", String.class))
                    .from(table("workflow_approvals"))
                    .where(field("workflow_id", String.class).eq(workflowId))
                    .fetchOne(field("status", String.class));
            if (existing == null) throw new IllegalArgumentException("Approval not found");
            if (!existing.equals(decision)) throw new IllegalStateException("Approval was already decided");
        }
        RecordWorkflow workflow = workflowClient.newWorkflowStub(RecordWorkflow.class, workflowId);
        workflow.decide(decision);
    }

    public record Approval(String workflowId, java.util.UUID recordId, String approver,
                           String status, Instant createdAt) {}
}
