package com.formbuilder.workflow;

import org.springframework.stereotype.Component;

@Component
public class RecordWorkflowImpl implements RecordWorkflow {
    private final WorkflowActivities activities;

    public RecordWorkflowImpl(WorkflowActivities activities) { this.activities = activities; }

    @Override
    public String run(WorkflowInput input) {
        activities.updateRecordStatus(input.recordId(), "WORKFLOW_STARTED");
        return "WORKFLOW_COMPLETED";
    }
}
