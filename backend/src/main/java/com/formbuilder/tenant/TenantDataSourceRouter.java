package com.formbuilder.tenant;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class TenantDataSourceRouter {
    private final TenantRegistry registry;
    private final String databaseUsername;
    private final String databasePassword;

    private final LoadingCache<String, HikariDataSource> pools = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofMinutes(10))
            .maximumSize(500)
            .removalListener((tenantId, pool, cause) -> {
                if (pool instanceof HikariDataSource hikari) hikari.close();
            })
            .build(this::createPool);

    public TenantDataSourceRouter(TenantRegistry registry,
                                  @Value("${spring.datasource.username}") String databaseUsername,
                                  @Value("${spring.datasource.password}") String databasePassword) {
        this.registry = registry;
        this.databaseUsername = databaseUsername;
        this.databasePassword = databasePassword;
    }

    public DSLContext dsl() {
        String tenantId = TenantContext.id();
        if (tenantId == null) throw new IllegalStateException("Tenant context is not initialized");
        return DSL.using(pools.get(tenantId).getConnection());
    }

    public HikariDataSource createPool(String tenantId) {
        Tenant tenant = registry.get(tenantId);
        if (!"ACTIVE".equalsIgnoreCase(tenant.status())) {
            throw new IllegalStateException("Tenant is not active: " + tenantId);
        }

        HikariConfig config = new HikariConfig();
        config.setPoolName("tenant-" + tenantId);
        config.setJdbcUrl("jdbc:postgresql://" + tenant.clusterHost() + "/" + tenant.dbName());
        config.setUsername(databaseUsername);
        config.setPassword(databasePassword);
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(0);
        config.setIdleTimeout(300_000);
        config.setMaxLifetime(1_800_000);
        config.setConnectionTimeout(5_000);
        return new HikariDataSource(config);
    }
}
