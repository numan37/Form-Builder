package com.formbuilder.forms;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record FormVersion(UUID formId, int version, JsonNode jsonSchema, JsonNode uiSchema, Instant createdAt) {}
