package com.apex.inventory.stock;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockMovement(UUID id,UUID branchId,String branchName,UUID productId,String sku,String productName,UUID performedByUserId,String performedBy,MovementType movementType,BigDecimal quantityDelta,BigDecimal quantityBefore,BigDecimal quantityAfter,String reference,String reason,Instant occurredAt) {}
