package com.formbuilder.records;

import java.time.Instant;
import java.util.UUID;

public record RecordSummary(UUID id, UUID formId, String status, String title, Instant createdAt) {}
