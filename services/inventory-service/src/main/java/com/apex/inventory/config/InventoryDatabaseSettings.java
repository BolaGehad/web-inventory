package com.apex.inventory.config;

import com.apex.inventory.database.DatabaseTarget;

import java.util.Map;
import java.util.Objects;

public final class InventoryDatabaseSettings {
    private final String jdbcUrl;
    private final String username;
    private final String password;

    private InventoryDatabaseSettings(String jdbcUrl, String username, String password) {
        DatabaseTarget.forInventory(jdbcUrl);
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
    }

    public static InventoryDatabaseSettings fromEnvironment(Map<String, String> environment) {
        Objects.requireNonNull(environment, "environment must not be null");
        return new InventoryDatabaseSettings(
                required(environment, "INVENTORY_DB_URL"),
                required(environment, "INVENTORY_DB_USERNAME"),
                required(environment, "INVENTORY_DB_PASSWORD"));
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
        return "InventoryDatabaseSettings[jdbcUrl=" + jdbcUrl + ", username=" + username + ", password=[REDACTED]]";
    }
}