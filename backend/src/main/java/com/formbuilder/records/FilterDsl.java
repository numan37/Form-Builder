package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public record FilterDsl(List<Node> and, List<Node> or, String sort, Integer limit, String cursor, String formId) {
    public FilterDsl() { this(List.of(), List.of(), null, 50, null, null); }
    public record Node(String field, String op, JsonNode value) {}
}
