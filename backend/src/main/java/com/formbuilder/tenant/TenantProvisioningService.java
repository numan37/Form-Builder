package com.formbuilder.tenant;

import org.flywaydb.core.Flyway;
import com.formbuilder.security.TenantKms;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.regex.Pattern;

@Service
public class TenantProvisioningService {
    private static final Pattern DATABASE_NAME = Pattern.compile("[A-Za-z0-9_]{1,63}");
    private final JdbcTemplate jdbcTemplate;
    private final TenantKms kmsService;
    private final TenantDataSourceRouter dataSourceRouter;
    private final String databaseUsername;
    private final String databasePassword;

    public TenantProvisioningService(JdbcTemplate jdbcTemplate, TenantKms kmsService,
                                     TenantDataSourceRouter dataSourceRouter,
                                     @org.springframework.beans.factory.annotation.Value("${spring.datasource.username}") String databaseUsername,
                                     @org.springframework.beans.factory.annotation.Value("${spring.datasource.password}") String databasePassword) {
        this.jdbcTemplate = jdbcTemplate;
        this.kmsService = kmsService;
        this.dataSourceRouter = dataSourceRouter;
        this.databaseUsername = databaseUsername;
        this.databasePassword = databasePassword;
    }

    public Tenant provision(CreateTenantRequest request) {
        String tenantId = UUID.randomUUID().toString();
        if (!DATABASE_NAME.matcher(request.dbName()).matches()) {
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
        if (!DATABASE_NAME.matcher(tenant.dbName()).matches()) {
            throw new IllegalStateException("Tenant database name is invalid");
        }
        dataSourceRouter.closePool(tenantId);
        try (var connection = DriverManager.getConnection(
                "jdbc:postgresql://" + tenant.clusterHost() + "/postgres", databaseUsername, databasePassword);
             var statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS \"" + tenant.dbName() + "\" WITH (FORCE)");
        } catch (SQLException exception) {
            throw new IllegalStateException("Tenant database deletion failed", exception);
        }
        if (tenant.kmsKeyId() != null && !tenant.kmsKeyId().isBlank()) {
            kmsService.disableKey(tenant.region(), tenant.kmsKeyId());
            kmsService.scheduleKeyDeletion(tenant.region(), tenant.kmsKeyId());
        }
        jdbcTemplate.update("UPDATE tenants SET status = 'DELETED' WHERE id = ?", tenantId);
    }
}
