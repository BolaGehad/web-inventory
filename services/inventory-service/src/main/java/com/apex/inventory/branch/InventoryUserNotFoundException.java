package com.apex.inventory.branch;

import java.util.UUID;

public class InventoryUserNotFoundException extends RuntimeException {
    public InventoryUserNotFoundException(UUID userId) {
        super("User not found: " + userId);
    }
}
