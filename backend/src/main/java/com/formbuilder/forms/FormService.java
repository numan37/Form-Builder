package com.formbuilder.forms;

import com.fasterxml.jackson.databind.JsonNode;
import com.formbuilder.tenant.TenantContext;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Service
public class FormService {
    private final TenantDataSourceRouter router;

    public FormService(TenantDataSourceRouter router) {
        this.router = router;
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
        DSLContext db = router.dsl();
        Integer version = db.select(field("current_version", Integer.class).plus(1))
                .from(table("forms")).where(field("id", UUID.class).eq(formId)).fetchOneInto(Integer.class);
        if (version == null) throw new IllegalArgumentException("Form not found: " + formId);
        db.insertInto(table("form_versions"))
                .columns(field("form_id", UUID.class), field("version", Integer.class),
                        field("json_schema", JSONB.class), field("ui_schema", JSONB.class))
                .values(formId, version, JSONB.jsonb(request.jsonSchema().toString()), JSONB.jsonb(request.uiSchema().toString()))
                .execute();
        db.update(table("forms")).set(field("current_version", Integer.class), version)
                .set(field("status", String.class), "PUBLISHED")
                .where(field("id", UUID.class).eq(formId)).execute();
        return get(formId);
    }

    public FormDefinition get(UUID id) {
        var record = router.dsl().select(field("id", UUID.class), field("key", String.class),
                        field("name", String.class), field("current_version", Integer.class), field("status", String.class))
                .from(table("forms")).where(field("id", UUID.class).eq(id)).fetchOne();
        if (record == null) throw new IllegalArgumentException("Form not found: " + id);
        return new FormDefinition(record.value1(), record.value2(), record.value3(), record.value4(), record.value5());
    }

    public List<FormDefinition> list() {
        return router.dsl().select(field("id", UUID.class), field("key", String.class),
                        field("name", String.class), field("current_version", Integer.class), field("status", String.class))
                .from(table("forms")).fetch(r -> new FormDefinition(r.value1(), r.value2(), r.value3(), r.value4(), r.value5()));
    }
}
