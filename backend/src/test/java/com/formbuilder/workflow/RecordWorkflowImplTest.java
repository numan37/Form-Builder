package com.formbuilder.workflow;

import io.temporal.client.WorkflowOptions;
import io.temporal.testing.TestWorkflowEnvironment;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecordWorkflowImplTest {
    @Test
    void executesOnlyDslStepsWhoseConditionsMatch() {
        try (TestWorkflowEnvironment environment = TestWorkflowEnvironment.newInstance()) {
            WorkerSetup.register(environment);
            environment.start();
            RecordWorkflow workflow = environment.getWorkflowClient().newWorkflowStub(
                    RecordWorkflow.class,
                    WorkflowOptions.newBuilder().setTaskQueue("workflow-test").build());

            String result = workflow.run(
                    new WorkflowInput("tenant", "record", "form", "record.created", "workflow"),
                    """
                    {"steps":[
                      {"condition":{"field":"data.amount","op":"gt","value":100},
                       "action":{"type":"status","value":"REVIEW"}},
                      {"condition":{"field":"data.amount","op":"lt","value":100},
                       "action":{"type":"status","value":"SKIPPED"}}
                    ]}
                    """);

            assertEquals("WORKFLOW_COMPLETED", result);
            assertEquals(List.of("REVIEW"), WorkerSetup.statuses);
        }
    }

    private static final class WorkerSetup {
        private static final List<String> statuses = new ArrayList<>();

        static void register(TestWorkflowEnvironment environment) {
            statuses.clear();
            var worker = environment.newWorker("workflow-test");
            worker.registerWorkflowImplementationTypes(RecordWorkflowImpl.class);
            worker.registerActivitiesImplementations(new RecordWorkflowActivities() {
                @Override public String getRecordData(String tenantId, String recordId) {
                    return "{\"data\":{\"amount\":150}}";
                }
                @Override public void updateRecordStatus(String tenantId, String recordId, String status) {
                    statuses.add(status);
                }
                @Override public void callWebhook(String targetUrl, String secret, String payload) {}
                @Override public void sendEmail(String recipient, String subject, String body) {}
                @Override public void requestApproval(String tenantId, String workflowId, String recordId, String approver) {}
            });
        }
    }
}
