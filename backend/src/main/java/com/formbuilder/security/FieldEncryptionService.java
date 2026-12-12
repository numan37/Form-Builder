package com.formbuilder.security;

import com.formbuilder.tenant.Tenant;
import com.formbuilder.tenant.TenantRegistry;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

@Service
public class FieldEncryptionService {
    private static final byte FORMAT_VERSION = 1;
    private static final int IV_LENGTH = 12;

    private final TenantRegistry tenantRegistry;
    private final TenantKms kmsService;
    private final SecureRandom random = new SecureRandom();

    public FieldEncryptionService(TenantRegistry tenantRegistry, TenantKms kmsService) {
        this.tenantRegistry = tenantRegistry;
        this.kmsService = kmsService;
    }

    public String encrypt(String tenantId, String plaintext) {
        if (plaintext == null) throw new IllegalArgumentException("plaintext is required");
        Tenant tenant = tenantRegistry.get(tenantId);
        if (tenant.kmsKeyId() == null || tenant.kmsKeyId().isBlank()) {
            throw new IllegalStateException("Tenant does not have a KMS key");
        }
        TenantKmsService.DataKey dataKey = kmsService.generateDataKey(tenant.region(), tenant.kmsKeyId());
        byte[] key = dataKey.plaintext();
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            cipher.updateAAD(tenantId.getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream output = new DataOutputStream(bytes)) {
                output.writeByte(FORMAT_VERSION);
                output.writeInt(dataKey.ciphertext().length);
                output.write(dataKey.ciphertext());
                output.write(iv);
                output.write(encrypted);
            }
            return Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to encrypt field value", exception);
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }

    public String decrypt(String tenantId, String ciphertext) {
        if (ciphertext == null) throw new IllegalArgumentException("ciphertext is required");
        Tenant tenant = tenantRegistry.get(tenantId);
        byte[] key = null;
        try (DataInputStream input = new DataInputStream(
                new ByteArrayInputStream(Base64.getDecoder().decode(ciphertext)))) {
            if (input.readByte() != FORMAT_VERSION) throw new IllegalArgumentException("Unsupported ciphertext format");
            int encryptedKeyLength = input.readInt();
            if (encryptedKeyLength < 1 || encryptedKeyLength > 16_384 || encryptedKeyLength > input.available() - IV_LENGTH) {
                throw new IllegalArgumentException("Invalid ciphertext envelope");
            }
            byte[] encryptedKey = input.readNBytes(encryptedKeyLength);
            byte[] iv = input.readNBytes(IV_LENGTH);
            byte[] encrypted = input.readAllBytes();
            key = kmsService.decryptDataKey(tenant.region(), tenant.kmsKeyId(), encryptedKey);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            cipher.updateAAD(tenantId.getBytes(StandardCharsets.UTF_8));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to decrypt field value", exception);
        } finally {
            if (key != null) Arrays.fill(key, (byte) 0);
        }
    }
}
