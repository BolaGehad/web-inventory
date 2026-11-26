package com.apex.inventory.notification.config;

import com.apex.inventory.database.DatabaseTarget;

import java.util.Map;
import java.util.Objects;

public final class NotificationDatabaseSettings {
    private final String jdbcUrl;
    private final String username;
    private final String password;

    private NotificationDatabaseSettings(String jdbcUrl, String username, String password) {
        DatabaseTarget.forNotifications(jdbcUrl);
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
    }

    public static NotificationDatabaseSettings fromEnvironment(Map<String, String> environment) {
        Objects.requireNonNull(environment, "environment must not be null");
        return new NotificationDatabaseSettings(
                required(environment, "NOTIFICATION_DB_URL"),
                required(environment, "NOTIFICATION_DB_USERNAME"),
                required(environment, "NOTIFICATION_DB_PASSWORD"));
    }

    private static String required(Map<String, String> environment, String name) {
        String value = environment.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }

    public String jdbcUrl() {
        return jdbcUrl;
    }

    public String username() {
        return username;
    }

    public String password() {
        return password;
    }

    @Override
    public String toString() {
        return "NotificationDatabaseSettings[jdbcUrl=" + jdbcUrl + ", username=" + username + ", password=[REDACTED]]";
    }
}