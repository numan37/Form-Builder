package com.formbuilder.tenant;

import org.flywaydb.core.Flyway;
import com.formbuilder.security.TenantKms;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class TenantProvisioningService {
    private final JdbcTemplate jdbcTemplate;
    private final TenantKms kmsService;

    public TenantProvisioningService(JdbcTemplate jdbcTemplate, TenantKms kmsService) {
        this.jdbcTemplate = jdbcTemplate;
        this.kmsService = kmsService;
    }

    public Tenant provision(CreateTenantRequest request) {
        String tenantId = UUID.randomUUID().toString();
        if (!request.dbName().matches("[A-Za-z0-9_]{1,63}")) {
            throw new IllegalArgumentException("dbName must contain only letters, numbers, and underscores");
        }
        String kmsKeyId = kmsService.createTenantKey(request.region(), tenantId);
        jdbcTemplate.update("INSERT INTO tenants(id, name, cluster_host, db_name, region, kms_key_id, tier, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, 'PROVISIONING')",
                tenantId, request.name(), "postgres:5432", request.dbName(), request.region(),
                kmsKeyId, request.tier());

        try {
            jdbcTemplate.execute("CREATE DATABASE \"" + request.dbName() + "\"");

            migrateOne(tenantId);
            jdbcTemplate.update("UPDATE tenants SET status = 'ACTIVE' WHERE id = ?", tenantId);
        } catch (RuntimeException exception) {
            jdbcTemplate.update("UPDATE tenants SET status = 'PROVISION_FAILED' WHERE id = ?", tenantId);
            kmsService.scheduleKeyDeletion(request.region(), kmsKeyId);
            throw exception;
        }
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
        Tenant tenant = jdbcTemplate.query("SELECT id, name, cluster_host, db_name, region, kms_key_id, tier, status FROM tenants WHERE id = ?",
                (rs, rowNum) -> new Tenant(rs.getString("id"), rs.getString("name"), rs.getString("cluster_host"),
                        rs.getString("db_name"), rs.getString("region"), rs.getString("kms_key_id"),
                        rs.getString("tier"), rs.getString("status")), tenantId)
                .stream().findFirst().orElseThrow(() -> new TenantNotFoundException(tenantId));
        if (!"SUSPENDED".equalsIgnoreCase(tenant.status())) {
            throw new IllegalStateException("Tenant must be suspended before deletion");
        }
        if (tenant.kmsKeyId() != null && !tenant.kmsKeyId().isBlank()) {
            kmsService.scheduleKeyDeletion(tenant.region(), tenant.kmsKeyId());
        }
        jdbcTemplate.update("UPDATE tenants SET status = 'DELETE_PENDING' WHERE id = ?", tenantId);
    }
}
