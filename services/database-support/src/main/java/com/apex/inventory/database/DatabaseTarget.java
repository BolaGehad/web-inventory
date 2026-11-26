package com.apex.inventory.database;

import java.net.URI;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Validates the database boundary configured for a service.
 *
 * Credentials are deliberately supplied separately from the JDBC URL so that
 * they are not exposed in URL diagnostics or connection-string logs.
 */
public record DatabaseTarget(String jdbcUrl, String databaseName) {
    private static final String JDBC_PREFIX = "jdbc:";
    private static final Pattern CREDENTIAL_QUERY_PARAMETER =
            Pattern.compile("(?i)(?:^|&)(?:user|password)=");

    public DatabaseTarget {
        Objects.requireNonNull(jdbcUrl, "jdbcUrl must not be null");
        Objects.requireNonNull(databaseName, "databaseName must not be null");

        if (!jdbcUrl.startsWith("jdbc:postgresql://")) {
            throw new IllegalArgumentException("Only PostgreSQL JDBC URLs are supported");
        }

        URI uri;
        try {
            uri = URI.create(jdbcUrl.substring(JDBC_PREFIX.length()));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid PostgreSQL JDBC URL", exception);
        }

        if (uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("JDBC URL must have a host and must not contain credentials");
        }

        String path = uri.getPath();
        if (path == null || !path.startsWith("/") || path.length() < 2 || path.substring(1).contains("/")) {
            throw new IllegalArgumentException("JDBC URL must identify exactly one database");
        }

        if (uri.getRawQuery() != null && CREDENTIAL_QUERY_PARAMETER.matcher(uri.getRawQuery()).find()) {
            throw new IllegalArgumentException("Supply database credentials separately from the JDBC URL");
        }

        String configuredDatabase = path.substring(1);
        if (!databaseName.equals(configuredDatabase)) {
            throw new IllegalArgumentException(
                    "Service database boundary mismatch: expected " + databaseName + " but URL targets " + configuredDatabase);
        }
    }

    public static DatabaseTarget forInventory(String jdbcUrl) {
        return new DatabaseTarget(jdbcUrl, "inventory_db");
    }

    public static DatabaseTarget forNotifications(String jdbcUrl) {
        return new DatabaseTarget(jdbcUrl, "notification_db");
    }

    public static void requireActualDatabaseName(String actualDatabase, String expectedDatabase) {
        if (!Objects.equals(actualDatabase, expectedDatabase)) {
            throw new IllegalStateException(
                    "Connected PostgreSQL database does not match service ownership; expected " + expectedDatabase);
        }
    }
}