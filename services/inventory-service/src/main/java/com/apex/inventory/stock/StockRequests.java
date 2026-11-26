package com.apex.inventory.stock;

import java.math.BigDecimal;
import java.util.UUID;

public final class StockRequests {
 private StockRequests() {}
 public record RecordMovement(UUID productId, MovementType movementType, BigDecimal quantity, String reference, String reason) {}
}
