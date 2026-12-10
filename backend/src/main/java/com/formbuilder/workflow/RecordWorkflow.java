package com.formbuilder.workflow;

import com.fasterxml.jackson.databind.JsonNode;

public interface RecordWorkflow {
    String run(WorkflowInput input);
}
