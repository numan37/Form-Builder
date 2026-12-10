package com.formbuilder.savedviews;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.records.FilterDsl;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class SavedViewService {
    private final TenantDataSourceRouter router;
    private final ObjectMapper objectMapper;

    public SavedViewService(TenantDataSourceRouter router, ObjectMapper objectMapper) {
        this.router = router;
        this.objectMapper = objectMapper;
    }

    public SavedView create(String userId, CreateSavedViewRequest request) {
        if (request.name() == null || request.name().isBlank()) throw new IllegalArgumentException("Name is required");
        UUID id = UUID.randomUUID();
        String filterJson = writeJson(request.filterDsl());
        router.dsl().insertInto(table("saved_views"))
                .columns(field("id", UUID.class), field("user_id", String.class), field("name", String.class), field("filter_dsl", JSONB.class))
                .values(id, userId, request.name(), JSONB.jsonb(filterJson)).execute();
        return get(id);
    }

    public SavedView get(UUID id) {
        var row = router.dsl().select(field("id", UUID.class), field("user_id", String.class), field("name", String.class),
                        field("filter_dsl", JSONB.class), field("created_at", Timestamp.class))
                .from(table("saved_views")).where(field("id", UUID.class).eq(id)).fetchOne();
        if (row == null) return null;
        return map(row.value1(), row.value2(), row.value3(), row.value4(), row.value5());
    }

    public List<SavedView> list(String userId) {
        List<SavedView> views = new ArrayList<>();
        var rows = router.dsl().select(field("id", UUID.class), field("user_id", String.class), field("name", String.class),
                        field("filter_dsl", JSONB.class), field("created_at", Timestamp.class))
                .from(table("saved_views")).where(field("user_id", String.class).eq(userId))
                .orderBy(field("created_at").desc()).fetch();
        rows.forEach(row -> views.add(map(row.value1(), row.value2(), row.value3(), row.value4(), row.value5())));
        return views;
    }

    public void delete(String userId, UUID id) {
        int deleted = router.dsl().deleteFrom(table("saved_views"))
                .where(field("id", UUID.class).eq(id).and(field("user_id", String.class).eq(userId))).execute();
        if (deleted == 0) throw new IllegalArgumentException("Saved view not found");
    }

    private SavedView map(UUID id, String userId, String name, JSONB filter, Timestamp createdAt) {
        FilterDsl filterDsl = readJson(filter.data());
        return new SavedView(id, userId, name, filterDsl, createdAt.toInstant());
    }

    private String writeJson(FilterDsl filter) {
        try { return objectMapper.writeValueAsString(filter); }
        catch (Exception exception) { throw new IllegalStateException("Could not serialize saved view", exception); }
    }

    private FilterDsl readJson(String json) {
        try { return objectMapper.readValue(json, FilterDsl.class); }
        catch (Exception exception) { throw new IllegalStateException("Could not deserialize saved view", exception); }
    }
}
