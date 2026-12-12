package com.formbuilder.query;

import com.formbuilder.records.FilterDsl;
import com.formbuilder.records.RecordSummary;
import com.formbuilder.forms.FormService;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class QueryService {
    private final TenantDataSourceRouter router;
    private final FilterCompiler compiler;
    private final FormService formService;

    public QueryService(TenantDataSourceRouter router, FilterCompiler compiler, FormService formService) {
        this.router = router;
        this.compiler = compiler;
        this.formService = formService;
    }

    public Page<RecordSummary> run(FilterDsl filter) {
        int limit = filter == null || filter.limit() == null
                ? 50 : Math.max(1, Math.min(filter.limit(), 200));
        DSLContext db = router.dsl();
        java.util.Set<String> allowedPaths = java.util.Set.of();
        org.jooq.Condition condition;
        if (filter != null && filter.formId() != null && !filter.formId().isBlank()) {
            java.util.UUID formId;
            try {
                formId = java.util.UUID.fromString(filter.formId());
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Invalid formId");
            }
            allowedPaths = formService.allowedDataPaths(formId);
            condition = compiler.compile(filter, allowedPaths)
                    .and(field("form_id", java.util.UUID.class).eq(formId));
        } else {
            condition = compiler.compile(filter);
        }
        org.jooq.Condition queryCondition = condition;
        if (filter != null && filter.cursor() != null && !filter.cursor().isBlank()) {
            try {
                var cursorId = java.util.UUID.fromString(filter.cursor());
                queryCondition = queryCondition.and(field("id", java.util.UUID.class).lt(cursorId));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Invalid cursor");
            }
        }
        List<org.jooq.Record5<java.util.UUID, java.util.UUID, String, JSONB, Timestamp>> rows =
                db.select(field("id", java.util.UUID.class), field("form_id", java.util.UUID.class),
                                field("status", String.class), field("data", JSONB.class), field("created_at", Timestamp.class))
                        .from(table("records"))
                        .where(queryCondition)
                        .orderBy(field("created_at").desc(), field("id").desc())
                        .limit(limit + 1)
                        .fetch();

        boolean hasMore = rows.size() > limit;
        if (hasMore) rows = rows.subList(0, limit);
        List<RecordSummary> summaries = new ArrayList<>();
        String nextCursor = null;
        for (var row : rows) {
            String title = row.value4() == null ? null : row.value4().data();
            summaries.add(new RecordSummary(row.value1(), row.value2(), row.value3(), title,
                    row.value5().toInstant()));
            nextCursor = row.value1().toString();
        }
        return new Page<>(summaries, hasMore ? nextCursor : null, hasMore);
    }

    public record Page<T>(List<T> items, String nextCursor, boolean hasMore) {}
}
