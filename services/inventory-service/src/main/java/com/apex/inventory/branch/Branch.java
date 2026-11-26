package com.apex.inventory.branch;

import java.time.Instant;
import java.util.UUID;

public record Branch(
        UUID id,
        String code,
        String name,
        String address,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {
}
