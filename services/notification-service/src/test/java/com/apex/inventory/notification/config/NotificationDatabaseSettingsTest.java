package com.apex.inventory.notification.config;

import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NotificationDatabaseSettingsTest {
    @Test
    void buildsADataSourceForInventoryDbWithNotificationSchema() {
        var dataSource = NotificationDataSourceFactory.fromEnvironment(Map.of(
                "NOTIFICATION_DB_URL", "jdbc:postgresql://localhost:5432/inventory_db",
                "NOTIFICATION_DB_USERNAME", "notification_app",
                "NOTIFICATION_DB_PASSWORD", "test-only-password"));

        PGSimpleDataSource postgres = assertInstanceOf(PGSimpleDataSource.class, dataSource);
        assertEquals("inventory_db", postgres.getDatabaseName());
        assertEquals("notification", postgres.getCurrentSchema());
        assertEquals("notification_app", postgres.getUser());
    }

    @Test
    void rejectsNonInventoryDatabaseAndMissingCredentials() {
        assertThrows(IllegalArgumentException.class, () -> NotificationDatabaseSettings.fromEnvironment(Map.of(
                "NOTIFICATION_DB_URL", "jdbc:postgresql://localhost:5432/notification_db",
                "NOTIFICATION_DB_USERNAME", "notification_app",
                "NOTIFICATION_DB_PASSWORD", "test-only-password")));
        assertThrows(IllegalArgumentException.class, () -> NotificationDatabaseSettings.fromEnvironment(Map.of()));
    }

    @Test
    void doesNotPrintTheDatabasePassword() {
        NotificationDatabaseSettings settings = NotificationDatabaseSettings.fromEnvironment(Map.of(
                "NOTIFICATION_DB_URL", "jdbc:postgresql://localhost:5432/inventory_db",
                "NOTIFICATION_DB_USERNAME", "notification_app",
                "NOTIFICATION_DB_PASSWORD", "test-only-password"));

        assertFalse(settings.toString().contains("test-only-password"));
    }
}
