package com.apex.inventory.notification.application;

import com.apex.inventory.notification.handler.NotificationApiHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class NotificationEventProcessorIntegrationTest {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    static DataSource dataSource;
    static final ObjectMapper JSON = new ObjectMapper().findAndRegisterModules();

    @BeforeAll static void migrate() {
        var ds = new org.postgresql.ds.PGSimpleDataSource();
        ds.setUrl(POSTGRES.getJdbcUrl()); ds.setUser(POSTGRES.getUsername()); ds.setPassword(POSTGRES.getPassword());
        dataSource = ds;
        Flyway.configure().dataSource(ds).schemas("notification").locations("classpath:db/migration/notification").load().migrate();
    }

    @Test void idempotentlyCreatesPerRecipientInboxItemsAndScopesApiToTokenSubject() throws Exception {
        var processor = new NotificationEventProcessor(dataSource, JSON);
        UUID recipient = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        String eventId = UUID.randomUUID().toString();
        Map<String, Object> event = event(eventId, recipient, other);
        assertEquals(2, processor.process(event));
        assertEquals(0, processor.process(event));

        var handler = new NotificationApiHandler(dataSource, JSON);
        var own = handler.handleRequest(api("GET", "/api/notifications", recipient), null);
        assertEquals(200, own.get("statusCode"));
        String body = String.valueOf(own.get("body"));
        assertTrue(body.contains("Low stock: Flour"));
        assertTrue(body.contains("\"unreadCount\":1"));

        var unauthorized = handler.handleRequest(Map.of("rawPath", "/api/notifications", "requestContext", Map.of()), null);
        assertEquals(401, unauthorized.get("statusCode"));
        var itemId = UUID.fromString(rowId(recipient, eventId));
        assertEquals(200, handler.handleRequest(api("PATCH", "/api/notifications/" + itemId + "/resolve", recipient), null).get("statusCode"));
        var afterResolve = handler.handleRequest(api("GET", "/api/notifications", recipient), null);
        assertTrue(String.valueOf(afterResolve.get("body")).contains("\"isRead\":false"));
        assertTrue(String.valueOf(afterResolve.get("body")).contains("\"isResolved\":true"));
        assertEquals(404, handler.handleRequest(api("PATCH", "/api/notifications/" + itemId + "/read", other), null).get("statusCode"));
        assertEquals(200, handler.handleRequest(api("PATCH", "/api/notifications/" + itemId + "/read", recipient), null).get("statusCode"));
    }

    private static Map<String, Object> event(String id, UUID... recipients) {
        return Map.of("eventId", id, "eventType", "STOCK_THRESHOLD_TRANSITION", "status", "LOW_STOCK",
                "branchId", UUID.randomUUID().toString(), "branchCode", "BR01", "recipientUserIds", List.of(recipients).stream().map(UUID::toString).toList(),
                "sku", "FLR-1", "productName", "Flour", "quantityOnHand", 2.5, "minimumQuantity", 5.0);
    }
    private static Map<String, Object> api(String method, String path, UUID subject) {
        Map<String, Object> claims = Map.of("sub", subject.toString());
        Map<String, Object> jwt = Map.of("claims", claims);
        Map<String, Object> authorizer = Map.of("jwt", jwt);
        Map<String, Object> context = Map.of("http", Map.of("method", method), "authorizer", authorizer);
        return Map.of("rawPath", path, "requestContext", context);
    }
    private static String rowId(UUID recipient, String eventId) throws Exception {
        try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement("SELECT id FROM notification.notifications WHERE recipient_user_id=? AND event_id=?")) {
            statement.setObject(1, recipient); statement.setString(2, eventId); try (var rows = statement.executeQuery()) { assertTrue(rows.next()); return rows.getObject(1).toString(); }
        }
    }
}
