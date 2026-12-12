package com.formbuilder.delivery;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WebhookPayloadFilterTest {
    private final WebhookPayloadFilter filter = new WebhookPayloadFilter(new ObjectMapper());

    @Test
    void filtersOutFieldsNotInSubscriptionAllowlist() throws Exception {
        String result = filter.applyFieldAllowlist(
                "{\"eventType\":\"record.created\",\"data\":{\"email\":\"a@example.test\",\"profile\":{\"name\":\"Ada\",\"ssn\":\"private\"}}}",
                "[\"email\",\"profile.name\"]");
        var json = new ObjectMapper().readTree(result);

        assertEquals("a@example.test", json.path("data").path("email").asText());
        assertEquals("Ada", json.path("data").path("profile").path("name").asText());
        assertFalse(json.path("data").path("profile").has("ssn"));
    }

    @Test
    void emptyAllowlistDoesNotExposeRecordData() throws Exception {
        var json = new ObjectMapper().readTree(filter.applyFieldAllowlist(
                "{\"data\":{\"email\":\"a@example.test\"}}", "[]"));
        assertTrue(json.path("data").isEmpty());
    }

    @Test
    void matchesExactEventNames() {
        assertTrue(filter.matchesEvent("[\"record.created\"]", "record.created"));
        assertFalse(filter.matchesEvent("[\"record.updated\"]", "record.created"));
    }
}
