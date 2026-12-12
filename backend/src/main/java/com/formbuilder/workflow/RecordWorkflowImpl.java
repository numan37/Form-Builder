package com.formbuilder.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.temporal.activity.ActivityOptions;
import io.temporal.workflow.Workflow;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RecordWorkflowImpl implements RecordWorkflow {
    private String decision;

    @Override
    public String run(WorkflowInput input, String definitionJson) {
        RecordWorkflowActivities activities = Workflow.newActivityStub(
                RecordWorkflowActivities.class,
                ActivityOptions.newBuilder()
                        .setStartToCloseTimeout(java.time.Duration.ofMinutes(5))
                        .build());
        try {
            JsonNode definition = new ObjectMapper().readTree(definitionJson);
            JsonNode record = new ObjectMapper().readTree(
                    activities.getRecordData(input.tenantId(), input.recordId()));
            JsonNode steps = definition.path("steps");
            if (!steps.isArray()) throw new IllegalArgumentException("Workflow steps must be an array");
            for (JsonNode step : steps) {
                long delaySeconds = step.path("waitSeconds").asLong(0);
                if (delaySeconds < 0 || delaySeconds > 604_800) {
                    throw new IllegalArgumentException("waitSeconds must be between 0 and 604800");
                }
                if (delaySeconds > 0) Workflow.sleep(Duration.ofSeconds(delaySeconds));
                if (!conditionMatches(step.path("condition"), record)) continue;
                executeAction(step.path("action"), input, activities);
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Workflow definition execution failed", exception);
        }
        return "WORKFLOW_COMPLETED";
    }

    @Override
    public void decide(String approvalDecision) {
        if (!"APPROVED".equals(approvalDecision) && !"REJECTED".equals(approvalDecision)) {
            throw new IllegalArgumentException("Decision must be APPROVED or REJECTED");
        }
        this.decision = approvalDecision;
    }

    private boolean conditionMatches(JsonNode condition, JsonNode record) {
        if (condition == null || condition.isMissingNode() || condition.isNull()) return true;
        String path = condition.path("field").asText(null);
        String op = condition.path("op").asText(null);
        if (path == null || op == null) throw new IllegalArgumentException("Condition requires field and op");
        JsonNode actual = path.startsWith("data.")
                ? resolve(record.path("data"), path.substring("data.".length()))
                : resolve(record, path);
        JsonNode expected = condition.get("value");
        return switch (op) {
            case "exists" -> actual != null && !actual.isNull();
            case "eq" -> actual != null && actual.equals(expected);
            case "ne" -> actual == null || !actual.equals(expected);
            case "gt" -> actual != null && expected != null && compare(actual, expected) > 0;
            case "lt" -> actual != null && expected != null && compare(actual, expected) < 0;
            case "contains" -> contains(actual, expected);
            default -> throw new IllegalArgumentException("Unsupported condition operation: " + op);
        };
    }

    private JsonNode resolve(JsonNode node, String path) {
        JsonNode value = node;
        for (String segment : path.split("\\.")) {
            value = value == null ? null : value.get(segment);
        }
        return value;
    }

    private int compare(JsonNode left, JsonNode right) {
        if (left == null || right == null) return Integer.MIN_VALUE;
        if (left.isNumber() && right.isNumber()) return Double.compare(left.asDouble(), right.asDouble());
        return left.asText().compareTo(right.asText());
    }

    private boolean contains(JsonNode actual, JsonNode expected) {
        if (actual == null || expected == null) return false;
        if (actual.isTextual()) return actual.asText().contains(expected.asText());
        if (actual.isArray()) {
            for (JsonNode value : actual) if (value.equals(expected)) return true;
        }
        if (actual.isObject() && expected.isTextual()) return actual.has(expected.asText());
        return false;
    }

    private void executeAction(JsonNode action, WorkflowInput input, RecordWorkflowActivities activities) {
        String type = action.path("type").asText(null);
        if (type == null) throw new IllegalArgumentException("Workflow action requires type");
        switch (type) {
            case "status":
                activities.updateRecordStatus(input.tenantId(), input.recordId(), action.path("value").asText());
                break;
            case "webhook":
                activities.callWebhook(action.path("targetUrl").asText(),
                        action.path("secret").asText(), action.path("payload").toString());
                break;
            case "email":
                activities.sendEmail(action.path("recipient").asText(),
                        action.path("subject").asText(), action.path("body").asText());
                break;
            case "approval":
                activities.requestApproval(input.tenantId(), input.workflowId(), input.recordId(),
                        action.path("approver").asText());
                Workflow.await(() -> decision != null);
                activities.updateRecordStatus(input.tenantId(), input.recordId(), decision);
                break;
            default:
                throw new IllegalArgumentException("Unsupported workflow action: " + type);
        }
    }
}
