package com.formbuilder.delivery;

import java.util.UUID;

public record Delivery(UUID id, UUID subscriptionId, String targetUrl, String secret, String payload) {}
