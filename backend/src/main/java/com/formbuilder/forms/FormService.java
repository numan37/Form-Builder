package com.formbuilder.forms;

import com.fasterxml.jackson.databind.JsonNode;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class FormService {
    private final TenantDataSourceRouter router;
    private final SchemaValidator schemaValidator;

    public FormService(TenantDataSourceRouter router, SchemaValidator schemaValidator) {
        this.router = router;
        this.schemaValidator = schemaValidator;
    }

    public FormDefinition create(CreateFormRequest request) {
        UUID id = UUID.randomUUID();
        DSLContext db = router.dsl();
        db.insertInto(table("forms"))
                .columns(field("id", UUID.class), field("key", String.class), field("name", String.class),
                        field("current_version", Integer.class), field("status", String.class))
                .values(id, request.key(), request.name(), 0, "DRAFT")
                .execute();
        return get(id);
    }

    public FormDefinition publishVersion(UUID formId, PublishVersionRequest request) {
        if (request.jsonSchema() == null || !request.jsonSchema().isObject()) {
            throw new IllegalArgumentException("jsonSchema must be a JSON object");
        }
        JsonNode uiSchema = request.uiSchema() == null ? com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode() : request.uiSchema();
        DSLContext db = router.dsl();
        return db.transactionResult(configuration -> {
            DSLContext tx = org.jooq.impl.DSL.using(configuration);
            Integer version = tx.select(field("current_version", Integer.class).plus(1))
                    .from(table("forms")).where(field("id", UUID.class).eq(formId)).forUpdate().fetchOneInto(Integer.class);
            if (version == null) throw new IllegalArgumentException("Form not found: " + formId);
            tx.insertInto(table("form_versions"))
                    .columns(field("form_id", UUID.class), field("version", Integer.class),
                            field("json_schema", JSONB.class), field("ui_schema", JSONB.class))
                    .values(formId, version, JSONB.jsonb(request.jsonSchema().toString()), JSONB.jsonb(uiSchema.toString()))
                    .execute();
            tx.update(table("forms")).set(field("current_version", Integer.class), version)
                    .set(field("status", String.class), "PUBLISHED")
                    .where(field("id", UUID.class).eq(formId)).execute();
            return get(formId);
        });
    }

    public FormDefinition get(UUID id) {
        var record = router.dsl().select(field("id", UUID.class), field("key", String.class),
                        field("name", String.class), field("current_version", Integer.class), field("status", String.class))
                .from(table("forms")).where(field("id", UUID.class).eq(id)).fetchOne();
        if (record == null) throw new IllegalArgumentException("Form not found: " + id);
        return new FormDefinition(record.value1(), record.value2(), record.value3(), record.value4(), record.value5());
    }

    public FormVersion getVersion(UUID formId, int version) {
        var record = router.dsl().select(field("form_id", UUID.class), field("version", Integer.class),
                        field("json_schema", JSONB.class), field("ui_schema", JSONB.class), field("created_at", java.time.OffsetDateTime.class))
                .from(table("form_versions"))
                .where(field("form_id", UUID.class).eq(formId).and(field("version", Integer.class).eq(version)))
                .fetchOne();
        if (record == null) throw new IllegalArgumentException("Form version not found");
        JsonNode schema = parseJson(record.value3().data());
        JsonNode uiSchema = parseJson(record.value4().data());
        return new FormVersion(record.value1(), record.value2(), schema, uiSchema, record.value5().toInstant());
    }

    public java.util.Set<String> allowedDataPaths(UUID formId) {
        FormDefinition form = get(formId);
        if (form.currentVersion() < 1) return java.util.Set.of();
        JsonNode schema = getVersion(formId, form.currentVersion()).jsonSchema();
        java.util.Set<String> paths = new java.util.HashSet<>();
        collectPaths(schema.path("properties"), "", paths);
        return java.util.Set.copyOf(paths);
    }

    private void collectPaths(JsonNode properties, String prefix, java.util.Set<String> paths) {
        if (!properties.isObject()) return;
        properties.fields().forEachRemaining(entry -> {
            String path = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            if (!entry.getValue().path("x-encrypted").asBoolean(false)) {
                paths.add(path);
                collectPaths(entry.getValue().path("properties"), path, paths);
            }
        });
    }

    private JsonNode parseJson(String text) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readTree(text);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Stored JSON is invalid", exception);
        }
    }

    public List<FormDefinition> list() {
        return router.dsl().select(field("id", UUID.class), field("key", String.class),
                        field("name", String.class), field("current_version", Integer.class), field("status", String.class))
                .from(table("forms")).fetch(r -> new FormDefinition(r.value1(), r.value2(), r.value3(), r.value4(), r.value5()));
    }
}
