package com.formbuilder.query;

import com.formbuilder.records.FilterDsl;
import org.jooq.Condition;
import org.jooq.JSONB;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.*;

@Component
public class FilterCompiler {
    private static final Set<String> OPS = Set.of("eq", "ne", "gt", "lt", "in", "contains", "exists");
    private static final Set<String> ALLOWED_FIELDS = Set.of("status", "form_id", "form_version", "created_at", "data");

    public Condition compile(FilterDsl filter, Set<String> allowedDataPaths) {
        Condition result = DSL.trueCondition();
        if (filter == null) return result;
        if (filter.and() != null) for (FilterDsl.Node node : filter.and()) result = result.and(compileNode(node, allowedDataPaths));
        if (filter.or() != null && !filter.or().isEmpty()) {
            Condition or = DSL.falseCondition();
            for (FilterDsl.Node node : filter.or()) or = or.or(compileNode(node, allowedDataPaths));
            result = result.and(or);
        }
        return result;
    }

    public Condition compile(FilterDsl filter) {
        return compile(filter, Set.of());
    }

    private Condition compileNode(FilterDsl.Node node, Set<String> allowedDataPaths) {
        if (node == null || node.field() == null || node.op() == null) throw new IllegalArgumentException("Invalid filter node");
        boolean dataPath = node.field().startsWith("data.");
        if (dataPath && !allowedDataPaths.contains(node.field().substring("data.".length()))) {
            throw new IllegalArgumentException("Unsupported form data field: " + node.field());
        }
        if (!dataPath && !ALLOWED_FIELDS.contains(node.field())) throw new IllegalArgumentException("Unsupported filter field: " + node.field());
        String op = node.op().toLowerCase(Locale.ROOT);
        if (!OPS.contains(op)) throw new IllegalArgumentException("Unsupported filter operation: " + op);
        Object value = node.value() == null ? null : node.value().isTextual() ? node.value().textValue() : node.value();
        if (dataPath) return compileJsonPath(node, op, node.field().substring("data.".length()));
        var column = DSL.field(DSL.name(node.field()));
        switch (op) {
            case "eq": return column.eq(DSL.val(value));
            case "ne": return column.ne(DSL.val(value));
            case "gt": return column.gt(DSL.val(value));
            case "lt": return column.lt(DSL.val(value));
            case "in":
                if (node.value() == null || !node.value().isArray()) {
                    throw new IllegalArgumentException("in filter requires an array");
                }
                if (node.value().isEmpty()) throw new IllegalArgumentException("in filter requires at least one value");
                Condition in = DSL.falseCondition();
                for (JsonNode item : node.value()) {
                    in = in.or(column.eq(DSL.val(item.isTextual() ? item.textValue() : item)));
                }
                return in;
            case "contains":
                if (node.value() == null) throw new IllegalArgumentException("contains filter requires a value");
                if (node.field().equals("data")) {
                    return DSL.field("data", JSONB.class).contains(JSONB.valueOf(node.value().toString()));
                }
                return column.cast(String.class).contains(DSL.val(String.valueOf(value)));
            case "exists": return column.isNotNull();
            default: throw new IllegalArgumentException("Unsupported filter operation: " + op);
        }
    }

    private Condition compileJsonPath(FilterDsl.Node node, String op, String path) {
        org.jooq.Field<JSONB> column = jsonPath(path);
        switch (op) {
            case "eq": return column.eq(jsonValue(node.value()));
            case "ne": return column.ne(jsonValue(node.value()));
            case "gt": return column.gt(jsonValue(node.value()));
            case "lt": return column.lt(jsonValue(node.value()));
            case "in":
                if (node.value() == null || !node.value().isArray() || node.value().isEmpty()) {
                    throw new IllegalArgumentException("in filter requires a non-empty array");
                }
                Condition in = DSL.falseCondition();
                for (JsonNode item : node.value()) in = in.or(column.eq(jsonValue(item)));
                return in;
            case "contains":
                if (node.value() == null) throw new IllegalArgumentException("contains filter requires a value");
                return column.contains(jsonValue(node.value()));
            case "exists": return column.isNotNull();
            default: throw new IllegalArgumentException("Unsupported filter operation: " + op);
        }
    }

    private org.jooq.Field<JSONB> jsonPath(String path) {
        List<org.jooq.Field<?>> args = new ArrayList<>();
        args.add(DSL.field(DSL.name("data"), JSONB.class));
        for (String segment : path.split("\\.")) args.add(DSL.val(segment));
        return DSL.function("jsonb_extract_path", JSONB.class, args.toArray(org.jooq.Field[]::new));
    }

    private JSONB jsonValue(JsonNode value) {
        if (value == null) throw new IllegalArgumentException("Filter operation requires a value");
        return JSONB.valueOf(value.toString());
    }
}
