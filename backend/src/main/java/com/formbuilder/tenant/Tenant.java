package com.formbuilder.tenant;

import jakarta.validation.constraints.NotBlank;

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
