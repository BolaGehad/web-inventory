package com.apex.inventory.catalogue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Product(UUID id, UUID categoryId, String categoryName, String sku, String name, String description,
                      BigDecimal unitPrice, BigDecimal quantityOnHand, BigDecimal minimumQuantity,
                      boolean active, Instant createdAt, Instant updatedAt) {}
