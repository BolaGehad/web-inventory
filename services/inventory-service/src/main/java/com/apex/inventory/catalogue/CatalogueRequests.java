package com.apex.inventory.catalogue;

import java.math.BigDecimal;
import java.util.UUID;

public final class CatalogueRequests {
    private CatalogueRequests() {}
    public record CreateCategory(String name, String description) {}
    public record UpdateCategory(String name, String description) {}
    public record CreateProduct(UUID categoryId, String sku, String name, String description, BigDecimal unitPrice, BigDecimal minimumQuantity) {
        public CreateProduct(UUID categoryId, String sku, String name, String description, BigDecimal unitPrice) {
            this(categoryId, sku, name, description, unitPrice, null);
        }
    }
    public record UpdateProduct(UUID categoryId, String sku, String name, String description, BigDecimal unitPrice, Boolean active, BigDecimal minimumQuantity) {
        public UpdateProduct(UUID categoryId, String sku, String name, String description, BigDecimal unitPrice, Boolean active) {
            this(categoryId, sku, name, description, unitPrice, active, null);
        }
    }
}
