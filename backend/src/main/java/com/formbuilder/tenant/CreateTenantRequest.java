package com.formbuilder.tenant;

public record Tenant(
        String id,
        String name,
        String clusterHost,
        String dbName,
        String region,
        String kmsKeyId,
        String tier,
        String status
) {}
