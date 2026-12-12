package com.formbuilder.records;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
class TenantDatabaseIntegrationTest {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void migratedTenantDatabasePersistsIdempotentlyAndFiltersJsonFields() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration/tenant")
                .load()
                .migrate();
        JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));

        UUID formId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        String idemKey = "submit-once";
        int inserted = jdbc.update("""
                INSERT INTO records(id, form_id, form_version, data, status, created_at, idem_key)
                VALUES (?, ?, 1, ?::jsonb, 'RECEIVED', NOW(), ?)
                ON CONFLICT (idem_key) DO NOTHING
                """, recordId, formId, "{\"email\":\"person@example.test\"}", idemKey);
        if (inserted > 0) {
            jdbc.update("""
                    INSERT INTO outbox(id, event_type, payload, status)
                    VALUES (?, 'record.created', ?::jsonb, 'PENDING')
                    """, recordId, "{\"recordId\":\"" + recordId + "\"}");
        }
        int duplicate = jdbc.update("""
                INSERT INTO records(id, form_id, form_version, data, status, created_at, idem_key)
                VALUES (?, ?, 1, ?::jsonb, 'RECEIVED', NOW(), ?)
                ON CONFLICT (idem_key) DO NOTHING
                """, UUID.randomUUID(), formId, "{\"email\":\"person@example.test\"}", idemKey);

        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM records WHERE data #> '{email}' = '\"person@example.test\"'::jsonb", Integer.class));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM outbox WHERE id = ?", Integer.class, recordId));
        assertEquals(0, duplicate);
    }
}
