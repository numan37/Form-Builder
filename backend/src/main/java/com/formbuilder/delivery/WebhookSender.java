package com.formbuilder.delivery;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

@Component
public class WebhookSender {
    private final HttpClient client = HttpClient.newHttpClient();
    private final CircuitBreaker circuitBreaker;
    private final Bulkhead bulkhead;

    public WebhookSender(CircuitBreakerRegistry circuitBreakerRegistry,
                         BulkheadRegistry bulkheadRegistry) {
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("tenant-webhooks");
        this.bulkhead = bulkheadRegistry.bulkhead("tenant-webhooks");
    }

    public void send(Delivery delivery) {
        try {
            java.util.function.Supplier<Void> sendCall = () -> {
                sendOnce(delivery);
                return null;
            };
            java.util.function.Supplier<Void> bulkheadCall =
                    Bulkhead.decorateSupplier(bulkhead, sendCall);
            java.util.function.Supplier<Void> protectedCall =
                    CircuitBreaker.decorateSupplier(circuitBreaker, bulkheadCall);
            protectedCall.get();
        } catch (Exception exception) {
            throw new IllegalStateException("Webhook delivery failed", exception);
        }
    }

    private void sendOnce(Delivery delivery) {
        try {
            String signature = hmac(delivery.secret(), delivery.payload());
            HttpRequest request = HttpRequest.newBuilder(URI.create(delivery.targetUrl()))
                    .header("Content-Type", "application/json")
                    .header("X-FormBuilder-Signature", "sha256=" + signature)
                    .header("X-FormBuilder-Delivery-ID", delivery.id().toString())
                    .POST(HttpRequest.BodyPublishers.ofString(delivery.payload(), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Webhook returned HTTP " + response.statusCode());
            }
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    private String hmac(String secret, String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }
}
