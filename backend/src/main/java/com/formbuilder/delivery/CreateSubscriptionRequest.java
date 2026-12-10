package com.formbuilder.delivery;

import com.fasterxml.jackson.databind.JsonNode;

public record CreateSubscriptionRequest(String targetUrl, String secret,
                                        JsonNode eventTypes, JsonNode fieldAllowlist) {}
