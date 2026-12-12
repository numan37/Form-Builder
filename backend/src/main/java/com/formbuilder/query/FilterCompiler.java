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
        if (filter.and() != null) for (FilterDsl.Node node : filter.and()) result = result.and(compileNode(node));
        if (filter.or() != null && !filter.or().isEmpty()) {
            Condition or = DSL.falseCondition();
            for (FilterDsl.Node node : filter.or()) or = or.or(compileNode(node));
            result = result.and(or);
        }
        return result;
    }

    private Condition compileNode(FilterDsl.Node node) {
        if (node == null || node.field() == null || node.op() == null) throw new IllegalArgumentException("Invalid filter node");
        if (!ALLOWED_FIELDS.contains(node.field())) throw new IllegalArgumentException("Unsupported filter field: " + node.field());
        String op = node.op().toLowerCase(Locale.ROOT);
        if (!OPS.contains(op)) throw new IllegalArgumentException("Unsupported filter operation: " + op);
        Object value = node.value() == null ? null : node.value().isTextual() ? node.value().textValue() : node.value();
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
                List<Object> values = new ArrayList<>();
                node.value().forEach(item -> values.add(item.isTextual() ? item.textValue() : item));
                if (values.isEmpty()) throw new IllegalArgumentException("in filter requires at least one value");
                return column.in(values);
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
}
