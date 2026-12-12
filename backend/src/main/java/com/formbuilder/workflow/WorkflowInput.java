package com.formbuilder.workflow;

public record WorkflowInput(String tenantId, String recordId, String formId, String eventType, String workflowId) {}
