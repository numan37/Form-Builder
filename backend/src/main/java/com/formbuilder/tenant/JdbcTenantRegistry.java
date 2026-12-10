package com.formbuilder.tenant;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JdbcTenantRegistry implements TenantRegistry {
    private final JdbcTemplate jdbcTemplate;

    public JdbcTenantRegistry(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Tenant get(String id) {
        return jdbcTemplate.query("SELECT id, name, cluster_host, db_name, region, kms_key_id, tier, status FROM tenants WHERE id = ?",
                (rs, rowNum) -> new Tenant(
                        rs.getString("id"), rs.getString("name"), rs.getString("cluster_host"),
                        rs.getString("db_name"), rs.getString("region"), rs.getString("kms_key_id"),
                        rs.getString("tier"), rs.getString("status")), id)
                .stream().findFirst().orElseThrow(() -> new TenantNotFoundException(id));
    }

    @Override
    public List<Tenant> all() {
        return jdbcTemplate.query("SELECT id, name, cluster_host, db_name, region, kms_key_id, tier, status FROM tenants WHERE status <> 'DELETED'",
                (rs, rowNum) -> new Tenant(
                        rs.getString("id"), rs.getString("name"), rs.getString("cluster_host"),
                        rs.getString("db_name"), rs.getString("region"), rs.getString("kms_key_id"),
                        rs.getString("tier"), rs.getString("status")));
    }
}
