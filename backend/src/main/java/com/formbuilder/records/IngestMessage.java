package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record IngestMessage(String tenantId, UUID formId, int formVersion, UUID recordId,
                            JsonNode payload, String idemKey, Instant receivedAt) {}
