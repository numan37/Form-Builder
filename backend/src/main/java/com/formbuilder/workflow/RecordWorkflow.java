package com.formbuilder.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface RecordWorkflow {
    @WorkflowMethod
    String run(WorkflowInput input);
}
