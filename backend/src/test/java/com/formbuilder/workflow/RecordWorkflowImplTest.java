package com.formbuilder.workflow;

import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowStub;
import io.temporal.api.common.v1.WorkflowExecution;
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

    @Test
    void executesWebhookAndEmailActions() {
        try (TestWorkflowEnvironment environment = TestWorkflowEnvironment.newInstance()) {
            WorkerSetup.register(environment);
            environment.start();
            RecordWorkflow workflow = environment.getWorkflowClient().newWorkflowStub(
                    RecordWorkflow.class,
                    WorkflowOptions.newBuilder().setTaskQueue("workflow-test").build());

            workflow.run(
                    new WorkflowInput("tenant", "record", "form", "record.created", "workflow"),
                    """
                    {"steps":[
                      {"action":{"type":"webhook","targetUrl":"https://hooks.example.test/event",
                        "secret":"test-secret","payload":{"event":"created"}}},
                      {"action":{"type":"email","recipient":"owner@example.test",
                        "subject":"New record","body":"A record was submitted"}}
                    ]}
                    """);

            assertEquals(List.of("https://hooks.example.test/event|test-secret|{\"event\":\"created\"}"),
                    WorkerSetup.webhooks);
            assertEquals(List.of("owner@example.test|New record|A record was submitted"), WorkerSetup.emails);
        }
    }

    @Test
    void waitsForAndAppliesApprovalSignal() {
        try (TestWorkflowEnvironment environment = TestWorkflowEnvironment.newInstance()) {
            WorkerSetup.register(environment);
            environment.start();
            WorkflowInput input = new WorkflowInput("tenant", "record", "form", "record.created", "approval-flow");
            String definition = """
                    {"steps":[{"action":{"type":"approval","approver":"reviewer@example.test"}}]}
                    """;
            WorkflowExecution execution = WorkflowClient.start(
                    environment.getWorkflowClient().newWorkflowStub(
                            RecordWorkflow.class,
                            WorkflowOptions.newBuilder().setTaskQueue("workflow-test")
                                    .setWorkflowId("approval-flow").build())::run,
                    input, definition);
            RecordWorkflow workflow = environment.getWorkflowClient().newWorkflowStub(
                    RecordWorkflow.class, execution.getWorkflowId());
            workflow.decide("APPROVED");

            assertEquals("WORKFLOW_COMPLETED", WorkflowStub.fromTyped(workflow).getResult(String.class));
            assertEquals(List.of("reviewer@example.test"), WorkerSetup.approvers);
            assertEquals(List.of("APPROVED"), WorkerSetup.statuses);
        }
    }

    private static final class WorkerSetup {
        private static final List<String> statuses = new ArrayList<>();
        private static final List<String> webhooks = new ArrayList<>();
        private static final List<String> emails = new ArrayList<>();
        private static final List<String> approvers = new ArrayList<>();

        static void register(TestWorkflowEnvironment environment) {
            statuses.clear();
            webhooks.clear();
            emails.clear();
            approvers.clear();
            var worker = environment.newWorker("workflow-test");
            worker.registerWorkflowImplementationTypes(RecordWorkflowImpl.class);
            worker.registerActivitiesImplementations(new RecordWorkflowActivities() {
                @Override public String getRecordData(String tenantId, String recordId) {
                    return "{\"data\":{\"amount\":150}}";
                }
                @Override public void updateRecordStatus(String tenantId, String recordId, String status) {
                    statuses.add(status);
                }
                @Override public void callWebhook(String targetUrl, String secret, String payload) {
                    webhooks.add(targetUrl + "|" + secret + "|" + payload);
                }
                @Override public void sendEmail(String recipient, String subject, String body) {
                    emails.add(recipient + "|" + subject + "|" + body);
                }
                @Override public void requestApproval(String tenantId, String workflowId, String recordId, String approver) {
                    approvers.add(approver);
                }
            });
        }
    }
}
