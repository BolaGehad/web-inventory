package com.apex.inventory.outbox;

import java.util.UUID;

public record OutboxEvent(UUID id, String eventType, String payload, int attempts, UUID leaseToken) {}
