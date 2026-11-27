package com.apex.inventory.notification.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.apex.inventory.notification.config.NotificationRuntime;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class NotificationApiHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {
    private final ObjectMapper json;
    private final DataSource dataSource;
    public NotificationApiHandler() { this(NotificationRuntime.dataSource(), NotificationRuntime.json()); }
    public NotificationApiHandler(DataSource dataSource, ObjectMapper json) { this.dataSource = dataSource; this.json = json; }

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
        UUID recipient = recipient(event);
        if (recipient == null) return response(401, Map.of("message", "Unauthorized"));
        try {
            Map<?, ?> requestContext = (Map<?, ?>) event.get("requestContext");
            Map<?, ?> http = requestContext != null && requestContext.get("http") instanceof Map<?, ?> values ? values : Map.of();
            String method = String.valueOf(http.get("method") == null ? "" : http.get("method"));
            String path = String.valueOf(event.getOrDefault("rawPath", ""));
            if (method.equals("GET") && path.endsWith("/unread-count")) return response(200, Map.of("unreadCount", unreadCount(recipient)));
            if (method.equals("GET") && path.endsWith("/api/notifications")) return response(200, list(recipient, event));
            var update = path.matches(".*/api/notifications/[0-9a-fA-F-]{36}/(read|resolve)$");
            if (method.equals("PATCH") && update) {
                String[] parts = path.split("/");
                UUID id = UUID.fromString(parts[parts.length - 2]);
                String action = parts[parts.length - 1];
                boolean changed = update(recipient, id, action);
                return response(changed ? 200 : 404, changed ? Map.of("updated", true) : Map.of("message", "Notification not found"));
            }
            return response(404, Map.of("message", "Route not found"));
        } catch (Exception error) {
            if (error instanceof IllegalArgumentException) return response(400, Map.of("message", error.getMessage()));
            return response(500, Map.of("message", "Notification request failed"));
        }
    }

    private Map<String, Object> list(UUID recipient, Map<String, Object> event) throws Exception {
        Map<?, ?> params = event.get("queryStringParameters") instanceof Map<?, ?> values ? values : Map.of();
        boolean unreadOnly = params != null && "true".equalsIgnoreCase(String.valueOf(params.get("unreadOnly")));
        int limit = 50;
        if (params != null && params.get("limit") != null) {
            try { limit = Integer.parseInt(String.valueOf(params.get("limit"))); }
            catch (NumberFormatException error) { throw new IllegalArgumentException("Invalid limit"); }
        }
        if (limit < 1 || limit > 100) throw new IllegalArgumentException("Limit must be between 1 and 100");
        String sql = "SELECT id,event_id,notification_type,title,message,payload->>'productName' product_name,is_read,is_resolved,created_at FROM notification.notifications WHERE recipient_user_id=?" + (unreadOnly ? " AND NOT is_read" : "") + " ORDER BY created_at DESC,id DESC LIMIT ?";
        try (Connection connection = dataSource.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, recipient); statement.setInt(2, limit);
            List<Map<String, Object>> items = new ArrayList<>();
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("id", rows.getObject("id").toString()); item.put("eventId", rows.getString("event_id"));
                    item.put("eventType", rows.getString("notification_type")); item.put("title", rows.getString("title"));
                    item.put("message", rows.getString("message")); item.put("productName", rows.getString("product_name"));
                    item.put("isRead", rows.getBoolean("is_read")); item.put("isResolved", rows.getBoolean("is_resolved"));
                    item.put("createdAt", rows.getObject("created_at").toString()); items.add(item);
                }
            }
            return Map.of("items", items, "unreadCount", unreadCount(connection, recipient));
        }
    }

    private int unreadCount(UUID recipient) throws Exception {
        try (Connection connection = dataSource.getConnection()) { return unreadCount(connection, recipient); }
    }
    private int unreadCount(Connection connection, UUID recipient) throws Exception {
        try (var statement = connection.prepareStatement("SELECT COUNT(*) FROM notification.notifications WHERE recipient_user_id=? AND NOT is_read")) {
            statement.setObject(1, recipient); try (var rows = statement.executeQuery()) { rows.next(); return rows.getInt(1); }
        }
    }
    private boolean update(UUID recipient, UUID id, String action) throws Exception {
        String column = action.equals("read") ? "is_read" : "is_resolved";
        String timestamp = action.equals("read") ? "read_at" : "resolved_at";
        try (Connection connection = dataSource.getConnection();
             var statement = connection.prepareStatement("UPDATE notification.notifications SET " + column + "=TRUE," + timestamp + "=COALESCE(" + timestamp + ",CURRENT_TIMESTAMP) WHERE id=? AND recipient_user_id=?")) {
            statement.setObject(1, id); statement.setObject(2, recipient); return statement.executeUpdate() == 1;
        }
    }
    private UUID recipient(Map<String, Object> event) {
        try {
            Map<?, ?> context = (Map<?, ?>) event.get("requestContext");
            Map<?, ?> authorizer = context == null ? null : (Map<?, ?>) context.get("authorizer");
            Map<?, ?> jwt = authorizer == null ? null : (Map<?, ?>) authorizer.get("jwt");
            Map<?, ?> claims = jwt == null ? (authorizer == null ? null : (Map<?, ?>) authorizer.get("claims")) : (Map<?, ?>) jwt.get("claims");
            return claims == null ? null : UUID.fromString(String.valueOf(claims.get("sub")));
        } catch (RuntimeException error) { return null; }
    }
    private Map<String, Object> response(int status, Object body) {
        try { return Map.of("statusCode", status, "headers", Map.of("content-type", "application/json"), "isBase64Encoded", false, "body", json.writeValueAsString(body)); }
        catch (Exception error) { return Map.of("statusCode", 500, "body", "{}"); }
    }
}
