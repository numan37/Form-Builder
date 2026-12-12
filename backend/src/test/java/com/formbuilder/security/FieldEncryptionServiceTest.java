package com.formbuilder.security;

import com.formbuilder.tenant.Tenant;
import com.formbuilder.tenant.TenantRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FieldEncryptionServiceTest {
    @Test
    void encryptsAndDecryptsUsingTenantKmsDataKeyAndTenantBoundAad() {
        byte[] key = new byte[32];
        java.util.Arrays.fill(key, (byte) 7);
        TenantKms kms = new TenantKms() {
            @Override public String createTenantKey(String region, String tenantId) { return "key-a"; }
            @Override public TenantKmsService.DataKey generateDataKey(String region, String keyId) {
                return new TenantKmsService.DataKey(key.clone(), new byte[]{1, 2, 3});
            }
            @Override public byte[] decryptDataKey(String region, String keyId, byte[] encryptedKey) { return key.clone(); }
            @Override public void disableKey(String region, String keyId) {}
            @Override public void scheduleKeyDeletion(String region, String keyId) {}
        };
        TenantRegistry registry = new TenantRegistry() {
            @Override public Tenant get(String id) { return tenant(id, "key-a"); }
            @Override public java.util.List<Tenant> all() { return java.util.List.of(); }
        };
        FieldEncryptionService service = new FieldEncryptionService(registry, kms);

        String ciphertext = service.encrypt("tenant-a", "sensitive value");

        assertNotEquals("sensitive value", ciphertext);
        assertEquals("sensitive value", service.decrypt("tenant-a", ciphertext));
        assertThrows(IllegalStateException.class, () -> service.decrypt("tenant-b", ciphertext));
        assertEquals(3, kms.generateDataKey("us-east-1", "key-a").ciphertext().length);
    }

    private Tenant tenant(String id, String kmsKeyId) {
        return new Tenant(id, "Tenant", "localhost:5432", "tenant_db", "us-east-1",
                kmsKeyId, "standard", "ACTIVE");
    }
}
