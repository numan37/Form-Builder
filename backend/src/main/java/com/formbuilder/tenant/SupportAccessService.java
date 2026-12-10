package com.formbuilder.tenant;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SupportAccessService {
    private final TenantRegistry registry;

    public SupportAccessService(TenantRegistry registry) { this.registry = registry; }

    public void requestAccess(String tenantId, String supportUserId, String reason) {
        registry.get(tenantId);
    }

    public void approve(String grantId, String approver) {}
    public void expire(String grantId) {}
}
