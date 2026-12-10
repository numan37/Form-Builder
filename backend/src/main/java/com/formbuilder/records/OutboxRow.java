package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.UUID;

public record OutboxRow(UUID id, String eventType, JsonNode payload) {}
