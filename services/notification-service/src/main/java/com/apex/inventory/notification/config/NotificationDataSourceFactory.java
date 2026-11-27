package com.apex.inventory.notification.config;

import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;
import java.util.Map;

public final class NotificationDataSourceFactory {
    private NotificationDataSourceFactory() {
    }

    public static DataSource fromEnvironment(Map<String, String> environment) {
        NotificationDatabaseSettings settings = NotificationDatabaseSettings.fromEnvironment(environment);
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setUrl(settings.jdbcUrl());
        dataSource.setUser(settings.username());
        dataSource.setPassword(settings.password());
        dataSource.setCurrentSchema("notification");
        return dataSource;
    }
}