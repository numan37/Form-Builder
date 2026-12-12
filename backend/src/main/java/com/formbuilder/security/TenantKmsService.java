package com.formbuilder.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.kms.KmsClient;
import software.amazon.awssdk.services.kms.model.CreateKeyRequest;
import software.amazon.awssdk.services.kms.model.DataKeySpec;
import software.amazon.awssdk.services.kms.model.DecryptRequest;
import software.amazon.awssdk.services.kms.model.GenerateDataKeyRequest;
import software.amazon.awssdk.services.kms.model.KeyUsageType;
import software.amazon.awssdk.services.kms.model.ScheduleKeyDeletionRequest;

import java.net.URI;

@Service
public class TenantKmsService implements TenantKms {
    private final String endpointUrl;

    public TenantKmsService(@Value("${aws.endpoint-url:}") String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }

    @Override
    public String createTenantKey(String region, String tenantId) {
        return withClient(region, client -> client.createKey(CreateKeyRequest.builder()
                .description("Form-Builder tenant key " + tenantId)
                .keyUsage(KeyUsageType.ENCRYPT_DECRYPT)
                .build()).keyMetadata().keyId());
    }

    @Override
    public DataKey generateDataKey(String region, String keyId) {
        return withClient(region, client -> {
            var response = client.generateDataKey(GenerateDataKeyRequest.builder()
                    .keyId(keyId)
                    .keySpec(DataKeySpec.AES_256)
                    .build());
            return new DataKey(response.plaintext().asByteArray(), response.ciphertextBlob().asByteArray());
        });
    }

    @Override
    public byte[] decryptDataKey(String region, String keyId, byte[] encryptedKey) {
        return withClient(region, client -> client.decrypt(DecryptRequest.builder()
                .keyId(keyId)
                .ciphertextBlob(SdkBytes.fromByteArray(encryptedKey))
                .build()).plaintext().asByteArray());
    }

    @Override
    public void scheduleKeyDeletion(String region, String keyId) {
        withClient(region, client -> {
            client.scheduleKeyDeletion(ScheduleKeyDeletionRequest.builder()
                    .keyId(keyId)
                    .pendingWindowInDays(7)
                    .build());
            return null;
        });
    }

    private <T> T withClient(String region, KmsOperation<T> operation) {
        var builder = KmsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(DefaultCredentialsProvider.create());
        if (endpointUrl != null && !endpointUrl.isBlank()) {
            builder.endpointOverride(URI.create(endpointUrl));
        }
        try (KmsClient client = builder.build()) {
            return operation.apply(client);
        }
    }

    private interface KmsOperation<T> {
        T apply(KmsClient client);
    }

    public record DataKey(byte[] plaintext, byte[] ciphertext) {}
}
