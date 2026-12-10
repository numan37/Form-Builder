package com.formbuilder.tenant;

import jakarta.validation.constraints.NotBlank;

public record CreateTenantRequest(
        @NotBlank String name,
        @NotBlank String dbName,
        @NotBlank String region,
        @NotBlank String tier
) {}
