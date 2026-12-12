package com.formbuilder.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.JSONB;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class WorkflowService {
    private final TenantDataSourceRouter router;
    private final ObjectMapper objectMapper;

    public WorkflowService(TenantDataSourceRouter router, ObjectMapper objectMapper) {
        this.router = router;
        this.objectMapper = objectMapper;
    }

    public WorkflowDefinition create(CreateWorkflowRequest request) {
        validateRequest(request);
        UUID id = UUID.randomUUID();
        router.dsl().insertInto(table("workflows"))
                .columns(field("id", UUID.class), field("key", String.class), field("name", String.class),
                        field("definition", JSONB.class), field("enabled", Boolean.class))
                .values(id, request.key(), request.name(), JSONB.jsonb(request.definition().toString()), false)
                .execute();
        return get(id);
    }

    public WorkflowDefinition update(UUID id, CreateWorkflowRequest request) {
        validateRequest(request);
        int updated = router.dsl().update(table("workflows"))
                .set(field("key", String.class), request.key())
                .set(field("name", String.class), request.name())
                .set(field("definition", JSONB.class), JSONB.jsonb(request.definition().toString()))
                .where(field("id", UUID.class).eq(id))
                .execute();
        if (updated == 0) throw new IllegalArgumentException("Workflow not found");
        return get(id);
    }

    private void validateRequest(CreateWorkflowRequest request) {
        if (request.key() == null || request.key().isBlank()) throw new IllegalArgumentException("Workflow key is required");
        if (request.name() == null || request.name().isBlank()) throw new IllegalArgumentException("Workflow name is required");
        if (request.definition() == null || !request.definition().isObject()) throw new IllegalArgumentException("Workflow definition must be a JSON object");
        JsonNode steps = request.definition().path("steps");
        if (!steps.isArray()) throw new IllegalArgumentException("Workflow definition steps must be an array");
        for (JsonNode step : steps) {
            JsonNode action = step.path("action");
            if (!action.isObject() || !java.util.Set.of("status", "webhook", "email", "approval")
                    .contains(action.path("type").asText())) {
                throw new IllegalArgumentException("Workflow step has an unsupported action");
            }
        }
    }

    public List<WorkflowDefinition> list() {
        List<WorkflowDefinition> list = new ArrayList<>();
        router.dsl().select(field("id", UUID.class), field("key", String.class), field("name", String.class),
                        field("definition", JSONB.class), field("enabled", Boolean.class))
                .from(table("workflows")).fetch().forEach(row -> list.add(map(row.value1(), row.value2(), row.value3(), row.value4(), row.value5())));
        return list;
    }

    public WorkflowDefinition get(UUID id) {
        var row = router.dsl().select(field("id", UUID.class), field("key", String.class), field("name", String.class),
                        field("definition", JSONB.class), field("enabled", Boolean.class))
                .from(table("workflows")).where(field("id", UUID.class).eq(id)).fetchOne();
        if (row == null) return null;
        return map(row.value1(), row.value2(), row.value3(), row.value4(), row.value5());
    }

    public WorkflowDefinition setEnabled(UUID id, boolean enabled) {
        int updated = router.dsl().update(table("workflows")).set(field("enabled", Boolean.class), enabled)
                .where(field("id", UUID.class).eq(id)).execute();
        if (updated == 0) throw new IllegalArgumentException("Workflow not found");
        return get(id);
    }

    public void delete(UUID id) {
        int deleted = router.dsl().deleteFrom(table("workflows")).where(field("id", UUID.class).eq(id)).execute();
        if (deleted == 0) throw new IllegalArgumentException("Workflow not found");
    }

    private WorkflowDefinition map(UUID id, String key, String name, JSONB json, boolean enabled) {
        try {
            JsonNode definition = objectMapper.readTree(json.data());
            return new WorkflowDefinition(id, key, name, definition, enabled);
        } catch (Exception exception) { throw new IllegalStateException("Invalid workflow JSON", exception); }
    }
}
