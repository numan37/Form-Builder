package com.formbuilder.delivery;

import java.time.Instant;
import java.util.UUID;

public record Subscription(UUID id, String targetUrl, String secret,
                           String eventTypes, String fieldAllowlist, boolean active,
                           Instant createdAt) {}
