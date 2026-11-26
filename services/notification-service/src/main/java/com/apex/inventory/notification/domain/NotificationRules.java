package com.apex.inventory.notification.domain;

public final class NotificationRules {
    private NotificationRules() {}
    public static String title(String status, String productName) {
        if (productName == null || productName.isBlank()) throw new IllegalArgumentException("productName is required");
        return switch (status) {
            case "LOW_STOCK" -> "Low stock: " + productName;
            case "OUT_OF_STOCK" -> "Out of stock: " + productName;
            case "IN_STOCK" -> "Stock recovered: " + productName;
            default -> throw new IllegalArgumentException("Unsupported stock alert status");
        };
    }
    public static String message(StockAlert event) {
        return switch (event.status()) {
            case "LOW_STOCK" -> event.productName() + " (" + event.sku() + ") in " + event.branchCode() + " is low: " + event.quantityOnHand() + " on hand; minimum is " + event.minimumQuantity() + ".";
            case "OUT_OF_STOCK" -> event.productName() + " (" + event.sku() + ") in " + event.branchCode() + " is out of stock.";
            case "IN_STOCK" -> event.productName() + " (" + event.sku() + ") in " + event.branchCode() + " has recovered above its stock threshold.";
            default -> throw new IllegalArgumentException("Unsupported stock alert status");
        };
    }
}
