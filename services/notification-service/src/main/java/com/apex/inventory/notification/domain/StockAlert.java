package com.apex.inventory.notification.domain;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record StockAlert(String eventId, String eventType, String status, UUID branchId,
                         List<UUID> recipientUserIds, String sku, String productName,
                         String branchCode, String quantityOnHand, String minimumQuantity,
                         Map<String, Object> payload) {}
