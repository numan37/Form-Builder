package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record RecordRow(UUID id, UUID formId, int formVersion, JsonNode data,
                        String status, Instant createdAt, String idemKey) {}
