package com.formbuilder.security;

public interface TenantKms {
    String createTenantKey(String region, String tenantId);
    TenantKmsService.DataKey generateDataKey(String region, String keyId);
    byte[] decryptDataKey(String region, String keyId, byte[] encryptedKey);
    void scheduleKeyDeletion(String region, String keyId);
}
