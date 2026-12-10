package com.formbuilder.forms;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record FormDefinition(UUID id, String key, String name, int currentVersion, String status) {}

class FormVersionValue {
    UUID formId;
    int version;
    JsonNode jsonSchema;
    JsonNode uiSchema;
    Instant createdAt;
}
