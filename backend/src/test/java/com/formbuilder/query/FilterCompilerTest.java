package com.formbuilder.query;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.formbuilder.records.FilterDsl;
import org.jooq.SQLDialect;
import org.jooq.conf.ParamType;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FilterCompilerTest {
    private final FilterCompiler compiler = new FilterCompiler();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void compilesAllowedJsonFieldPathWithBoundValues() throws Exception {
        var value = objectMapper.readTree("\"person@example.test\"");
        var filter = new FilterDsl(
                List.of(new FilterDsl.Node("data.contact.email", "eq", value)),
                List.of(), null, 50, null, "form-id");

        var condition = compiler.compile(filter, Set.of("contact.email"));
        String sql = DSL.using(SQLDialect.POSTGRES).render(condition);

        assertTrue(sql.contains("jsonb_extract_path"));
        assertTrue(sql.contains("?"));
        assertFalse(sql.contains("person@example.test"));
    }

    @Test
    void rejectsPathsNotDeclaredByFormSchema() throws Exception {
        var value = objectMapper.readTree("\"secret\"");
        var filter = new FilterDsl(
                List.of(new FilterDsl.Node("data.password", "eq", value)),
                List.of(), null, 50, null, "form-id");

        assertThrows(IllegalArgumentException.class, () -> compiler.compile(filter, Set.of("email")));
    }

    @Test
    void bindsEveryPartOfADeclaredJsonPath() throws Exception {
        var value = objectMapper.readTree("\"x\"");
        var filter = new FilterDsl(
                List.of(new FilterDsl.Node("data.email) OR TRUE --", "eq", value)),
                List.of(), null, 50, null, "form-id");

        String sql = DSL.using(SQLDialect.POSTGRES)
                .render(compiler.compile(filter, Set.of("email) OR TRUE --")));
        assertTrue(sql.contains("jsonb_extract_path"));
        assertFalse(sql.contains("OR TRUE"));
    }
}
