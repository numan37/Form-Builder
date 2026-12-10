package com.formbuilder.forms;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;

public record CreateFormRequest(@NotBlank String key, @NotBlank String name) {}
record PublishVersionRequest(JsonNode jsonSchema, JsonNode uiSchema) {}
