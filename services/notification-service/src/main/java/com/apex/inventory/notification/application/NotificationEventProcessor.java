package com.apex.inventory.notification.application;

import com.apex.inventory.notification.domain.NotificationRules;
import com.apex.inventory.notification.domain.StockAlert;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.math.BigDecimal;

public class NotificationEventProcessor {
    private final DataSource dataSource;
    private final ObjectMapper json;

    public NotificationEventProcessor(DataSource dataSource, ObjectMapper json) {
        this.dataSource = dataSource;
        this.json = json;
    }

    public int process(Map<String, Object> raw) {
        StockAlert event = validate(raw);
        if (event.recipientUserIds().isEmpty()) return 0;
        String title = NotificationRules.title(event.status(), event.productName());
        String message = NotificationRules.message(event);
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int inserted = 0;
                String payload = json.writeValueAsString(event.payload());
                for (UUID recipient : event.recipientUserIds()) {
                    int claimed;
                    try (var statement = connection.prepareStatement("INSERT INTO notification.processed_events(event_id,recipient_user_id) VALUES(?,?) ON CONFLICT(event_id,recipient_user_id) DO NOTHING")) {
                        statement.setString(1, event.eventId()); statement.setObject(2, recipient); claimed = statement.executeUpdate();
                    }
                    if (claimed == 0) continue;
                    try (var statement = connection.prepareStatement("INSERT INTO notification.notifications(recipient_user_id,event_id,notification_type,title,message,payload) VALUES(?,?,?,?,?,?::jsonb) ON CONFLICT(event_id,recipient_user_id) DO NOTHING")) {
                        statement.setObject(1, recipient); statement.setString(2, event.eventId()); statement.setString(3, event.status()); statement.setString(4, title); statement.setString(5, message); statement.setString(6, payload); inserted += statement.executeUpdate();
                    }
                }
                connection.commit();
                return inserted;
            } catch (Exception error) {
                connection.rollback();
                throw error;
            }
        } catch (Exception error) {
            throw new IllegalStateException("Could not process stock alert " + event.eventId(), error);
        }
    }

    public static StockAlert validate(Map<String, Object> raw) {
        if (raw == null) throw new IllegalArgumentException("Event body is required");
        String eventId = text(raw, "eventId");
        if (eventId.length() > 80) throw new IllegalArgumentException("eventId is too long");
        String eventType = text(raw, "eventType");
        if (!"STOCK_THRESHOLD_TRANSITION".equals(eventType)) throw new IllegalArgumentException("Unsupported event type");
        String status = text(raw, "status");
        if (!List.of("LOW_STOCK", "OUT_OF_STOCK", "IN_STOCK").contains(status)) throw new IllegalArgumentException("Unsupported stock alert status");
        Object recipientsRaw = raw.get("recipientUserIds");
        if (!(recipientsRaw instanceof List<?> values)) throw new IllegalArgumentException("recipientUserIds must be an array");
        List<UUID> recipients = new ArrayList<>();
        for (Object value : values) recipients.add(UUID.fromString(String.valueOf(value)));
        UUID branchId = UUID.fromString(String.valueOf(raw.get("branchId")));
        String quantity = decimal(raw, "quantityOnHand");
        String minimum = decimal(raw, "minimumQuantity");
        return new StockAlert(eventId, eventType, status, branchId, recipients.stream().distinct().toList(),
                text(raw, "sku"), text(raw, "productName"), text(raw, "branchCode"),
                quantity, minimum, raw);
    }

    private static String text(Map<String, Object> raw, String field) {
        Object value = raw.get(field);
        if (!(value instanceof String string) || string.isBlank()) throw new IllegalArgumentException(field + " is required");
        return string;
    }

    private static String decimal(Map<String, Object> raw, String field) {
        try {
            BigDecimal value = new BigDecimal(String.valueOf(raw.get(field)));
            if (value.signum() < 0) throw new IllegalArgumentException(field + " cannot be negative");
            return value.stripTrailingZeros().toPlainString();
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(field + " must be a non-negative number", error);
        }
    }
}
