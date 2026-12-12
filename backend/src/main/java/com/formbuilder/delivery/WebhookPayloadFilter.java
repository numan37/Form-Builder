package com.formbuilder.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class WebhookPayloadFilter {
    private final ObjectMapper objectMapper;

    public WebhookPayloadFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean matchesEvent(String eventTypesJson, String eventType) {
        try {
            JsonNode types = objectMapper.readTree(eventTypesJson);
            if (!types.isArray()) throw new IllegalArgumentException("eventTypes must be an array");
            if (types.isEmpty()) return true;
            for (JsonNode value : types) {
                if (value.isTextual() && value.textValue().equals(eventType)) return true;
            }
            return false;
        } catch (Exception exception) {
            throw new IllegalStateException("Subscription event types are invalid JSON", exception);
        }
    }

    public String applyFieldAllowlist(String payload, String allowlistJson) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            JsonNode allowlist = objectMapper.readTree(allowlistJson);
            if (!allowlist.isArray()) throw new IllegalArgumentException("fieldAllowlist must be an array");
            if (!event.has("data")) return payload;
            ObjectNode filtered = objectMapper.createObjectNode();
            for (JsonNode field : allowlist) {
                if (!field.isTextual()) continue;
                String path = field.textValue();
                if (path.isBlank()) continue;
                copyAllowedPath(event.path("data"), filtered, path.split("\\."));
            }
            ((ObjectNode) event).set("data", filtered);
            return objectMapper.writeValueAsString(event);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not apply subscription field allowlist", exception);
        }
    }

    private void copyAllowedPath(JsonNode source, ObjectNode target, String[] path) {
        if (path.length == 0 || Arrays.stream(path).anyMatch(String::isBlank)) return;
        JsonNode value = source.get(path[0]);
        if (value == null) return;
        if (path.length == 1) {
            target.set(path[0], value.deepCopy());
            return;
        }
        if (!value.isObject()) return;
        ObjectNode child = target.has(path[0]) && target.get(path[0]).isObject()
                ? (ObjectNode) target.get(path[0])
                : objectMapper.createObjectNode();
        copyAllowedPath(value, child, Arrays.copyOfRange(path, 1, path.length));
        target.set(path[0], child);
    }
}
