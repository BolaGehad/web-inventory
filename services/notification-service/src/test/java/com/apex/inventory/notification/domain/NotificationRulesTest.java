package com.apex.inventory.notification.domain;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotificationRulesTest {
    @Test void createsDistinctReadableTitles() {
        assertEquals("Low stock: Flour", NotificationRules.title("LOW_STOCK", "Flour"));
        assertEquals("Out of stock: Flour", NotificationRules.title("OUT_OF_STOCK", "Flour"));
        assertEquals("Stock recovered: Flour", NotificationRules.title("IN_STOCK", "Flour"));
    }
    @Test void rejectsUnknownStatesAndMissingProductName() {
        assertThrows(IllegalArgumentException.class, () -> NotificationRules.title("UNKNOWN", "Flour"));
        assertThrows(IllegalArgumentException.class, () -> NotificationRules.title("LOW_STOCK", " "));
    }
}
