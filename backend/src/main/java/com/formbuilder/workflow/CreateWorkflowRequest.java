package com.formbuilder.workflow;

import com.fasterxml.jackson.databind.JsonNode;

public record CreateWorkflowRequest(String key, String name, JsonNode definition) {}
