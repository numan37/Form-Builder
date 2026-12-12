package com.formbuilder.workflow;

import io.temporal.workflow.Workflow;
import org.springframework.stereotype.Component;

@Component
public class RecordWorkflowImpl implements RecordWorkflow {
    @Override
    public String run(WorkflowInput input) {
        RecordWorkflowActivities activities = Workflow.newActivityStub(
                RecordWorkflowActivities.class,
                io.temporal.activity.ActivityOptions.newBuilder()
                        .setStartToCloseTimeout(java.time.Duration.ofMinutes(5))
                        .build());
        activities.updateRecordStatus(input.recordId(), "WORKFLOW_STARTED");
        return "WORKFLOW_COMPLETED";
    }
}
