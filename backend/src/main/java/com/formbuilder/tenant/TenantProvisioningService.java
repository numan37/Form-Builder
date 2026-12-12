package com.formbuilder.tenant;

import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class TenantProvisioningService {
    private final JdbcTemplate jdbcTemplate;

    public TenantProvisioningService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Tenant provision(CreateTenantRequest request) {
        String tenantId = UUID.randomUUID().toString();
        jdbcTemplate.update("INSERT INTO tenants(id, name, cluster_host, db_name, region, kms_key_id, tier, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, 'PROVISIONING')",
                tenantId, request.name(), "postgres:5432", request.dbName(), request.region(),
                "pending", request.tier());

        jdbcTemplate.execute("CREATE DATABASE " + request.dbName().replaceAll("[^a-zA-Z0-9_]", "_"));

        migrateOne(tenantId);
        jdbcTemplate.update("UPDATE tenants SET status = 'ACTIVE', kms_key_id = ? WHERE id = ?",
                "kms-" + tenantId, tenantId);
        return jdbcTemplate.queryForObject("SELECT id, name, cluster_host, db_name, region, kms_key_id, tier, status FROM tenants WHERE id = ?",
                (rs, rowNum) -> new Tenant(rs.getString("id"), rs.getString("name"), rs.getString("cluster_host"),
                        rs.getString("db_name"), rs.getString("region"), rs.getString("kms_key_id"),
                        rs.getString("tier"), rs.getString("status")), tenantId);
    }

    public void migrateAll() {
        List<String> ids = jdbcTemplate.queryForList("SELECT id FROM tenants", String.class);
        ids.forEach(this::migrateOne);
    }

    public void migrateOne(String tenantId) {
        jdbcTemplate.query("SELECT cluster_host, db_name FROM tenants WHERE id = ?", rs -> {
            if (rs.next()) {
                Flyway.configure()
                        .dataSource("jdbc:postgresql://" + rs.getString("cluster_host") + "/" + rs.getString("db_name"),
                                "formbuilder", "formbuilder-local")
                        .locations("classpath:db/migration/tenant")
                        .load().migrate();
            }
        }, tenantId);
    }

    public void suspend(String tenantId) {
        int updated = jdbcTemplate.update("UPDATE tenants SET status = 'SUSPENDED' WHERE id = ?", tenantId);
        if (updated == 0) throw new TenantNotFoundException(tenantId);
    }

    public void delete(String tenantId) {
        int suspended = jdbcTemplate.update("UPDATE tenants SET status = 'DELETE_PENDING' WHERE id = ?", tenantId);
        if (suspended == 0) throw new TenantNotFoundException(tenantId);
    }
}
