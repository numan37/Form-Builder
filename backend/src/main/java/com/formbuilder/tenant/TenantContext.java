package com.formbuilder.tenant;

public final class TenantContext {
    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void setTenant(String tenantId) {
        CURRENT.set(tenantId);
    }

    public static String id() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
