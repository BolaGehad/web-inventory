package com.apex.inventory.catalogue;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

final class CatalogueRules {
    private CatalogueRules() {}
    static String name(String value, String label, int max) {
        if (value == null || value.isBlank() || value.trim().length() > max) throw new IllegalArgumentException(label + " is required and must be at most " + max + " characters");
        return value.trim();
    }
    static String optionalText(String value, int max) {
        if (value == null) return null;
        String result = value.trim();
        if (result.length() > max) throw new IllegalArgumentException("Description must be at most " + max + " characters");
        return result.isEmpty() ? null : result;
    }
    static String sku(String value) { return name(value, "SKU", 80).toUpperCase(Locale.ROOT); }
    static BigDecimal price(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.scale() > 2 || value.precision() > 14) throw new IllegalArgumentException("Unit price must be non-negative and have at most two decimal places");
        return value;
    }
    static BigDecimal minimumQuantity(BigDecimal value) {
        if (value == null) return null;
        if (value.signum() < 0 || value.scale() > 3 || value.precision() > 14) throw new IllegalArgumentException("Minimum quantity must be non-negative and have at most three decimal places");
        return value;
    }
    static UUID id(UUID value, String label) { if (value == null) throw new IllegalArgumentException(label + " is required"); return value; }
}
