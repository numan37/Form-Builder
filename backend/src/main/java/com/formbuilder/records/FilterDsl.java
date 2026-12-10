package com.formbuilder.records;

import org.jooq.Condition;

import java.util.List;

public record FilterDsl(
        List<FilterDsl.Node> and,
        List<FilterDsl.Node> or,
        String sort,
        Integer limit,
        String cursor
) {
    public FilterDsl() { this(List.of(), List.of(), null, 50, null); }

    public record Node(String field, String op, Object value) {}
}
