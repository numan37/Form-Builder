package com.formbuilder.delivery;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebhookSenderTest {
    @Test
    void sendsSignedPayloadToSubscription() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        AtomicReference<String> signature = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/hook", exchange -> {
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            signature.set(exchange.getRequestHeaders().getFirst("X-FormBuilder-Signature"));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            String payload = "{\"eventType\":\"record.created\"}";
            new WebhookSender(CircuitBreakerRegistry.ofDefaults(), BulkheadRegistry.ofDefaults())
                    .send(new Delivery(java.util.UUID.randomUUID(), java.util.UUID.randomUUID(),
                            "http://127.0.0.1:" + server.getAddress().getPort() + "/hook",
                            "secret", payload));
            assertEquals(payload, body.get());
            assertEquals("sha256=" + hmac("secret", payload), signature.get());
        } finally {
            server.stop(0);
        }
    }

    private String hmac(String secret, String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }
}
