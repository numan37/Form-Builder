package com.formbuilder.admin;

import com.formbuilder.tenant.CreateTenantRequest;
import com.formbuilder.tenant.Tenant;
import com.formbuilder.tenant.TenantProvisioningService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/admin/tenants")
public class TenantAdminController {
    private final TenantProvisioningService provisioningService;

    public TenantAdminController(TenantProvisioningService provisioningService) {
        this.provisioningService = provisioningService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Tenant create(@Valid @RequestBody CreateTenantRequest request) {
        return provisioningService.provision(request);
    }

    @PostMapping("/{tenantId}/migrate")
    public void migrate(@PathVariable String tenantId) {
        provisioningService.migrateOne(tenantId);
    }

    @PostMapping("/migrate-all")
    public void migrateAll() {
        provisioningService.migrateAll();
    }

    @PostMapping("/{tenantId}/suspend")
    public void suspend(@PathVariable String tenantId) {
        provisioningService.suspend(tenantId);
    }

    @PostMapping("/{tenantId}/delete")
    public void delete(@PathVariable String tenantId) {
        provisioningService.delete(tenantId);
    }

    @DeleteMapping("/{tenantId}")
    public void erase(@PathVariable String tenantId) {
        provisioningService.delete(tenantId);
    }
}
