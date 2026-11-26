package com.apex.inventory.notification.config;

import com.apex.inventory.notification.application.NotificationEventProcessor;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.util.Map;

public final class NotificationRuntime {
    private static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();
    private NotificationRuntime() {}
    public static ObjectMapper json() { return JSON; }
    private static class RuntimeState {
        private static final DataSource DATA_SOURCE = NotificationDataSourceFactory.fromEnvironment(System.getenv());
        private static final NotificationEventProcessor EVENTS = new NotificationEventProcessor(DATA_SOURCE, JSON);
    }
    public static DataSource dataSource() { return RuntimeState.DATA_SOURCE; }
    public static NotificationEventProcessor events() { return RuntimeState.EVENTS; }
}
