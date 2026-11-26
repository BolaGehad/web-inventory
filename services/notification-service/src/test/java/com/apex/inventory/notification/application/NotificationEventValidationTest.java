package com.apex.inventory.notification.application;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class NotificationEventValidationTest {
    @Test void validatesEventAndRemovesDuplicateRecipientIds() {
        UUID recipient = UUID.randomUUID();
        var event = NotificationEventProcessor.validate(Map.of(
                "eventId", UUID.randomUUID().toString(), "eventType", "STOCK_THRESHOLD_TRANSITION", "status", "IN_STOCK",
                "branchId", UUID.randomUUID().toString(), "recipientUserIds", List.of(recipient.toString(), recipient.toString()),
                "sku", "FLOUR-1", "productName", "Flour", "branchCode", "MAIN", "quantityOnHand", 6.5, "minimumQuantity", 5));
        assertEquals(List.of(recipient), event.recipientUserIds());
        assertThrows(IllegalArgumentException.class, () -> NotificationEventProcessor.validate(Map.of(
                "eventId", "evt", "eventType", "STOCK_THRESHOLD_TRANSITION", "status", "IN_STOCK",
                "branchId", UUID.randomUUID().toString(), "recipientUserIds", List.of(), "sku", "X",
                "productName", "X", "branchCode", "MAIN", "quantityOnHand", -1, "minimumQuantity", 0)));
    }
}
