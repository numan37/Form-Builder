package com.formbuilder.query;

import com.formbuilder.records.FilterDsl;
import org.jooq.Condition;
import org.jooq.JSONB;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class FilterCompiler {
    private static final Set<String> OPS = Set.of("eq", "ne", "gt", "lt", "in", "contains", "exists");
    private static final Set<String> ALLOWED_FIELDS = Set.of("status", "form_id", "form_version", "created_at", "data");

    public Condition compile(FilterDsl filter) {
        Condition result = DSL.trueCondition();
        if (filter == null) return result;
        if (filter.and() != null) {
            for (FilterDsl.Node node : filter.and()) result = result.and(compileNode(node));
        }
        if (filter.or() != null && !filter.or().isEmpty()) {
            Condition orCondition = DSL.falseCondition();
            for (FilterDsl.Node node : filter.or()) orCondition = orCondition.or(compileNode(node));
            result = result.and(orCondition);
        }
        return result;
    }

    private Condition compileNode(FilterDsl.Node node) {
        if (node == null || node.field() == null || node.op() == null) {
            throw new IllegalArgumentException("Invalid filter node");
        }
        String fieldName = node.field();
        if (!ALLOWED_FIELDS.contains(fieldName)) throw new IllegalArgumentException("Unsupported filter field: " + fieldName);
        String op = node.op().toLowerCase(Locale.ROOT);
        if (!OPS.contains(op)) throw new IllegalArgumentException("Unsupported filter operation: " + op);

        if (fieldName.equals("data") && node.field().length() > 0) {
            return compileJsonCondition(node);
        }

        var column = DSL.field(DSL.name(fieldName));
        return switch (op) {
            case "eq" -> column.eq(DSL.val(node.value()));
            case "ne" -> column.ne(DSL.val(node.value()));
            case "gt" -> column.gt(DSL.val(node.value()));
            case "lt" -> column.lt(DSL.val(node.value()));
            case "in" -> node.value() instanceof Collection<?> values
                    ? column.in(values.stream().map(DSL::val).toList())
                    : throw new IllegalArgumentException("in filter requires a collection");
            case "contains" -> column.contains(DSL.val(node.value()));
            case "exists" -> column.isNotNull();
            default -> throw new IllegalArgumentException("Unsupported filter operation: " + op);
        };
    }

    private Condition compileJsonCondition(FilterDsl.Node node) {
        var json = DSL.field(DSL.name("data"), JSONB.class);
        return switch (node.op().toLowerCase(Locale.ROOT)) {
            case "eq" -> json.eq(JSONB.valueOf(String.valueOf(node.value())));
            case "ne" -> json.ne(JSONB.valueOf(String.valueOf(node.value())));
            case "contains" -> json.contains(JSONB.valueOf(String.valueOf(node.value())));
            case "exists" -> json.isNotNull();
            default -> throw new IllegalArgumentException("JSON data does not support: " + node.op());
        };
    }
}
