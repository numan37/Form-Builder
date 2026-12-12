package com.formbuilder.records;

import com.formbuilder.security.TenantKms;
import com.formbuilder.security.TenantKmsService;
import com.formbuilder.tenant.TenantDataSourceRouter;
import com.formbuilder.tenant.TenantProvisioningService;
import com.formbuilder.tenant.Tenant;
import com.formbuilder.tenant.TenantRegistry;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;
import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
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

    @Test
    void erasesSuspendedTenantDatabaseAndSchedulesKeyDestruction() {
        JdbcTemplate registry = new JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
        registry.execute("""
                CREATE TABLE tenants (
                  id VARCHAR(36) PRIMARY KEY, name TEXT NOT NULL, cluster_host TEXT NOT NULL,
                  db_name VARCHAR(63) NOT NULL, region VARCHAR(50) NOT NULL,
                  kms_key_id TEXT, tier TEXT NOT NULL, status TEXT NOT NULL
                )
                """);
        String tenantId = UUID.randomUUID().toString();
        String dbName = "erase_" + UUID.randomUUID().toString().replace("-", "");
        String clusterHost = POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(5432);
        registry.execute("CREATE DATABASE \"" + dbName + "\"");
        registry.update("""
                INSERT INTO tenants(id, name, cluster_host, db_name, region, kms_key_id, tier, status)
                VALUES (?, 'Erase test', ?, ?, 'us-east-1', 'kms-test-key', 'standard', 'ACTIVE')
                """, tenantId, clusterHost, dbName);
        List<String> keyActions = new ArrayList<>();
        TenantKms kms = new TenantKms() {
            @Override public String createTenantKey(String region, String tenantId) { throw new UnsupportedOperationException(); }
            @Override public TenantKmsService.DataKey generateDataKey(String region, String keyId) { throw new UnsupportedOperationException(); }
            @Override public byte[] decryptDataKey(String region, String keyId, byte[] encryptedKey) { throw new UnsupportedOperationException(); }
            @Override public void disableKey(String region, String keyId) { keyActions.add("disabled"); }
            @Override public void scheduleKeyDeletion(String region, String keyId) { keyActions.add("scheduled"); }
        };
        TenantRegistry tenantRegistry = new TenantRegistry() {
            @Override public Tenant get(String id) { throw new UnsupportedOperationException(); }
            @Override public List<Tenant> all() { return List.of(); }
        };
        TenantDataSourceRouter router = new TenantDataSourceRouter(
                tenantRegistry, POSTGRES.getUsername(), POSTGRES.getPassword());
        var service = new TenantProvisioningService(registry, kms, router,
                POSTGRES.getUsername(), POSTGRES.getPassword());

        assertThrows(IllegalStateException.class, () -> service.delete(tenantId));
        registry.update("UPDATE tenants SET status = 'SUSPENDED' WHERE id = ?", tenantId);
        service.delete(tenantId);

        assertEquals(0, registry.queryForObject(
                "SELECT count(*) FROM pg_database WHERE datname = ?", Integer.class, dbName));
        assertEquals("DELETED", registry.queryForObject(
                "SELECT status FROM tenants WHERE id = ?", String.class, tenantId));
        assertEquals(List.of("disabled", "scheduled"), keyActions);
    }
}
