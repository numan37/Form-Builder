package com.formbuilder.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import io.temporal.workflow.SignalMethod;

@WorkflowInterface
public interface RecordWorkflow {
    @WorkflowMethod
    String run(WorkflowInput input, String definitionJson);

    @SignalMethod
    void decide(String decision);
}
