package com.apex.inventory.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InventoryDatabaseSettingsTest {
    @Test
    void loadsTheInventoryCredentialsFromTheInventoryEnvironmentVariables() {
        InventoryDatabaseSettings settings = InventoryDatabaseSettings.fromEnvironment(Map.of(
                "INVENTORY_DB_URL", "jdbc:postgresql://localhost:5432/inventory_db",
                "INVENTORY_DB_USERNAME", "inventory_app",
                "INVENTORY_DB_PASSWORD", "test-only-password"));

        assertEquals("jdbc:postgresql://localhost:5432/inventory_db", settings.jdbcUrl());
        assertEquals("inventory_app", settings.username());
        assertFalse(settings.toString().contains("test-only-password"));
    }

    @Test
    void rejectsAUrlForTheNotificationDatabase() {
        assertThrows(IllegalArgumentException.class, () -> InventoryDatabaseSettings.fromEnvironment(Map.of(
                "INVENTORY_DB_URL", "jdbc:postgresql://localhost:5432/notification_db",
                "INVENTORY_DB_USERNAME", "inventory_app",
                "INVENTORY_DB_PASSWORD", "test-only-password")));
    }

    @Test
    void requiresEachCredentialAndConnectionSetting() {
        assertThrows(IllegalArgumentException.class, () -> InventoryDatabaseSettings.fromEnvironment(Map.of()));
    }
}