package com.apex.inventory.database;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseTargetTest {
    @Test
    void acceptsEachServiceDatabaseAndKeepsCredentialsOutsideUrl() {
        assertDoesNotThrow(() -> DatabaseTarget.forInventory(
                "jdbc:postgresql://localhost:5432/inventory_db?sslmode=require"));
        assertDoesNotThrow(() -> DatabaseTarget.forNotifications(
                "jdbc:postgresql://db.internal:5432/inventory_db"));
    }

    @Test
    void rejectsNonCanonicalDatabaseTargets() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> DatabaseTarget.forInventory("jdbc:postgresql://localhost:5432/other_db"));

        assertTrue(exception.getMessage().contains("inventory_db"));

        IllegalArgumentException notifException = assertThrows(
                IllegalArgumentException.class,
                () -> DatabaseTarget.forNotifications("jdbc:postgresql://localhost:5432/notification_db"));

        assertTrue(notifException.getMessage().contains("inventory_db"));
    }

    @Test
    void rejectsCredentialsEmbeddedInJdbcUrl() {
        assertThrows(
                IllegalArgumentException.class,
                () -> DatabaseTarget.forInventory(
                        "jdbc:postgresql://user:secret@localhost:5432/inventory_db"));
        assertThrows(
                IllegalArgumentException.class,
                () -> DatabaseTarget.forInventory(
                        "jdbc:postgresql://localhost:5432/inventory_db?user=user&password=secret"));
    }

    @Test
    void rejectsMalformedOrNonPostgresUrls() {
        assertThrows(IllegalArgumentException.class, () -> DatabaseTarget.forInventory("jdbc:h2:mem:inventory"));
        assertThrows(IllegalArgumentException.class, () -> DatabaseTarget.forInventory("jdbc:postgresql://"));
        assertThrows(IllegalArgumentException.class, () -> DatabaseTarget.forInventory(
                "jdbc:postgresql://localhost:5432/inventory_db/notification_db"));
    }

    @Test
    void verifiesTheActualConnectedDatabaseName() {
        assertDoesNotThrow(() -> DatabaseTarget.requireActualDatabaseName("inventory_db", "inventory_db"));
        assertThrows(
                IllegalStateException.class,
                () -> DatabaseTarget.requireActualDatabaseName("notification_db", "inventory_db"));
    }
}