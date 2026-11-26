package com.apex.inventory.report;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class ReportRepository {
    private final JdbcTemplate jdbc;
    public ReportRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Map<String, Object> dashboard(UUID branchId) {
        return jdbc.queryForMap("SELECT COUNT(DISTINCT p.id) AS \"totalProducts\",COUNT(DISTINCT p.category_id) AS \"totalCategories\",COUNT(*) FILTER (WHERE bi.quantity_on_hand>0 AND bi.quantity_on_hand<=bi.minimum_quantity) AS \"lowStockProducts\",COUNT(*) FILTER (WHERE COALESCE(bi.quantity_on_hand,0)=0 AND COALESCE(bi.minimum_quantity,0)>0) AS \"outOfStockProducts\" FROM products p LEFT JOIN branch_inventory bi ON bi.product_id=p.id AND (?::uuid IS NULL OR bi.branch_id=?) WHERE p.active", branchId, branchId);
    }

    public List<Map<String, Object>> movementTrend(UUID branchId, int days, String bucket) {
        String trunc = bucket.equals("week") ? "week" : "day";
        return jdbc.queryForList("SELECT date_trunc('" + trunc + "',occurred_at) AS \"period\",COALESCE(SUM(GREATEST(quantity_delta,0)),0) AS \"inbound\",COALESCE(SUM(GREATEST(-quantity_delta,0)),0) AS \"outbound\" FROM stock_movements WHERE (?::uuid IS NULL OR branch_id=?) AND occurred_at>=CURRENT_TIMESTAMP-(? * INTERVAL '1 day') GROUP BY 1 ORDER BY 1", branchId, branchId, days);
    }

    public List<Map<String, Object>> valuation(UUID branchId) {
        return jdbc.queryForList("SELECT c.id AS \"categoryId\",c.name AS \"categoryName\",COUNT(DISTINCT p.id) AS \"skuCount\",COALESCE(SUM(bi.quantity_on_hand*p.unit_price),0) AS \"valuation\" FROM categories c LEFT JOIN products p ON p.category_id=c.id AND p.active LEFT JOIN branch_inventory bi ON bi.product_id=p.id AND (?::uuid IS NULL OR bi.branch_id=?) GROUP BY c.id,c.name ORDER BY valuation DESC,c.name", branchId, branchId);
    }

    public List<Map<String, Object>> replenishment(UUID branchId, int limit) {
        return jdbc.queryForList("SELECT b.id AS \"branchId\",b.code AS \"branchCode\",b.name AS \"branchName\",p.id AS \"productId\",p.sku,p.name AS \"productName\",c.name AS \"categoryName\",bi.quantity_on_hand AS \"quantityOnHand\",bi.minimum_quantity AS \"minimumQuantity\",GREATEST(bi.minimum_quantity-bi.quantity_on_hand,0) AS \"reorderQuantity\",CASE WHEN bi.quantity_on_hand=0 THEN 'OUT_OF_STOCK' ELSE 'LOW_STOCK' END AS \"status\" FROM branch_inventory bi JOIN branches b ON b.id=bi.branch_id JOIN products p ON p.id=bi.product_id JOIN categories c ON c.id=p.category_id WHERE p.active AND bi.quantity_on_hand<=bi.minimum_quantity AND (?::uuid IS NULL OR bi.branch_id=?) ORDER BY CASE WHEN bi.quantity_on_hand=0 THEN 0 ELSE 1 END,bi.quantity_on_hand/NULLIF(bi.minimum_quantity,0),p.name LIMIT ?", branchId, branchId, limit);
    }

    public List<Map<String, Object>> deadStock(UUID branchId, int days, int limit) {
        return jdbc.queryForList("SELECT b.id AS \"branchId\",b.code AS \"branchCode\",p.id AS \"productId\",p.sku,p.name AS \"productName\",c.name AS \"categoryName\",bi.quantity_on_hand AS \"quantityOnHand\",p.unit_price AS \"unitPrice\",bi.quantity_on_hand*p.unit_price AS \"inventoryValue\",MAX(sm.occurred_at) AS \"lastMovementAt\" FROM branch_inventory bi JOIN branches b ON b.id=bi.branch_id JOIN products p ON p.id=bi.product_id JOIN categories c ON c.id=p.category_id LEFT JOIN stock_movements sm ON sm.branch_id=bi.branch_id AND sm.product_id=bi.product_id WHERE p.active AND bi.quantity_on_hand>0 AND (?::uuid IS NULL OR bi.branch_id=?) GROUP BY b.id,b.code,p.id,p.sku,p.name,c.name,bi.quantity_on_hand,p.unit_price HAVING MAX(sm.occurred_at) IS NULL OR MAX(sm.occurred_at)<CURRENT_TIMESTAMP-(? * INTERVAL '1 day') ORDER BY \"inventoryValue\" DESC,p.name LIMIT ?", branchId, branchId, days, limit);
    }

    public List<Map<String, Object>> latestReplenishment(UUID branchId, int limit) { return replenishment(branchId, limit); }

    public List<Map<String, Object>> latestMovements(UUID branchId, int limit) {
        return jdbc.queryForList("SELECT sm.id AS \"id\",b.code AS \"branchCode\",p.name AS \"productName\",p.sku AS \"sku\",sm.movement_type AS \"movementType\",sm.quantity_delta AS \"quantityDelta\",sm.occurred_at AS \"occurredAt\" FROM stock_movements sm JOIN branches b ON b.id=sm.branch_id JOIN products p ON p.id=sm.product_id WHERE (?::uuid IS NULL OR sm.branch_id=?) ORDER BY sm.occurred_at DESC,sm.id DESC LIMIT ?", branchId, branchId, limit);
    }
}
