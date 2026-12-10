package com.formbuilder.delivery;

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

    public void send(Delivery delivery) {
        try {
            String signature = hmac(delivery.secret(), delivery.payload());
            HttpRequest request = HttpRequest.newBuilder(URI.create(delivery.targetUrl()))
                    .header("Content-Type", "application/json")
                    .header("X-FormBuilder-Signature", "sha256=" + signature)
                    .header("X-FormBuilder-Delivery-ID", delivery.id().toString())
                    .POST(HttpRequest.BodyPublishers.ofString(delivery.payload(), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) throw new IllegalStateException("Webhook returned HTTP " + response.statusCode());
        } catch (Exception exception) {
            throw new IllegalStateException("Webhook delivery failed", exception);
        }
    }

    private String hmac(String secret, String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }
}
