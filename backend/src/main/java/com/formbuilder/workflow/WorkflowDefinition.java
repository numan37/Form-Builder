package com.formbuilder.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;

public record WorkflowDefinition(UUID id, String key, String name, JsonNode definition, boolean enabled) {}
