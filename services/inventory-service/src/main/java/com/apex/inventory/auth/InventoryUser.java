package com.apex.inventory.auth;

import java.util.List;
import java.util.UUID;

public record InventoryUser(
        UUID id,
        String email,
        String passwordHash,
        String displayName,
        boolean enabled,
        List<String> roles) {
}
