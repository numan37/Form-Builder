package com.formbuilder.tenant;

import java.util.List;

public interface TenantRegistry {
    Tenant get(String id);
    List<Tenant> all();
}
