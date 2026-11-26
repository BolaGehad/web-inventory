package com.apex.inventory.stock;

import java.math.BigDecimal;
import java.util.UUID;

public record StockResult(UUID productId,String sku,String productName,UUID branchId,BigDecimal quantityBefore,BigDecimal quantityDelta,BigDecimal quantityAfter,BigDecimal minimumQuantity,String status,StockMovement movement) {}
