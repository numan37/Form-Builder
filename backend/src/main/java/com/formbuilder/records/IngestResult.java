package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.UUID;

public record IngestResult(UUID recordId, String status) {}
