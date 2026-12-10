package com.formbuilder.forms;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;

public record PublishVersionRequest(@NotNull JsonNode jsonSchema, @NotNull JsonNode uiSchema) {}
