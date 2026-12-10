package com.formbuilder.records;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.tenant.TenantDataSourceRouter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Timestamp;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@RestController
@RequestMapping("/v1/export")
public class ExportController {
    private final TenantDataSourceRouter router;
    private final ObjectMapper objectMapper;

    public ExportController(TenantDataSourceRouter router, ObjectMapper objectMapper) {
        this.router = router;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/records")
    public String exportRecords(@RequestParam(defaultValue = "") String since) {
        var query = router.dsl().select(field("id", UUID.class), field("form_id", UUID.class),
                        field("form_version", Integer.class), field("data", org.jooq.JSONB.class),
                        field("status", String.class), field("created_at", Timestamp.class))
                .from(table("records")).orderBy(field("created_at").asc()).limit(1000);
        var rows = query.fetch();
        return rows.formatJSON();
    }
}
