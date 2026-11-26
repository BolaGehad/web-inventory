package com.apex.inventory.catalogue;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CatalogueRepository {
    private static final String CATEGORY_SQL = "SELECT c.id,c.name,c.description,c.created_at,c.updated_at,COUNT(p.id) product_count FROM categories c LEFT JOIN products p ON p.category_id=c.id";
    private static final String PRODUCT_COLUMNS = "p.id,p.category_id,c.name category_name,p.sku,p.name,p.description,p.unit_price,COALESCE(bi.quantity_on_hand,0) quantity_on_hand,COALESCE(bi.minimum_quantity,0) minimum_quantity,p.active,p.created_at,p.updated_at";
    private final JdbcTemplate jdbc;
    public CatalogueRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Category> categories() { return jdbc.query(CATEGORY_SQL + " GROUP BY c.id ORDER BY LOWER(c.name),c.id", this::mapCategory); }
    public Optional<Category> category(UUID id) { return jdbc.query(CATEGORY_SQL + " WHERE c.id=? GROUP BY c.id", this::mapCategory, id).stream().findFirst(); }
    public Category createCategory(UUID id,String name,String description) { jdbc.update("INSERT INTO categories(id,name,description) VALUES(?,?,?)",id,name,description); return category(id).orElseThrow(); }
    public Category updateCategory(UUID id,String name,String description) { jdbc.update("UPDATE categories SET name=?,description=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",name,description,id); return category(id).orElseThrow(); }
    public void requireCategory(UUID id) { if (!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM categories WHERE id=?)",Boolean.class,id))) throw new CatalogueNotFoundException("Category",id); }

    public List<Product> products(UUID branchId,String search,boolean includeInactive) {
        String sql="SELECT "+PRODUCT_COLUMNS+" FROM products p JOIN categories c ON c.id=p.category_id LEFT JOIN branch_inventory bi ON bi.product_id=p.id AND bi.branch_id=? WHERE (? OR p.active)";
        if (search == null) {
            sql += " ORDER BY LOWER(p.name),p.id";
            return jdbc.query(sql,this::product,branchId,includeInactive);
        }
        sql += " AND (p.name ILIKE ? OR p.sku ILIKE ?) ORDER BY LOWER(p.name),p.id";
        String like="%"+search+"%";
        return jdbc.query(sql,this::product,branchId,includeInactive,like,like);
    }
    public Optional<Product> product(UUID id,UUID branchId) { return jdbc.query("SELECT "+PRODUCT_COLUMNS+" FROM products p JOIN categories c ON c.id=p.category_id LEFT JOIN branch_inventory bi ON bi.product_id=p.id AND bi.branch_id=? WHERE p.id=?",this::product,branchId,id).stream().findFirst(); }
    public Product createProduct(UUID id,UUID categoryId,String sku,String name,String description,java.math.BigDecimal price,java.math.BigDecimal minimumQuantity,UUID branchId) {
        jdbc.update("INSERT INTO products(id,category_id,sku,name,description,unit_price) VALUES(?,?,?,?,?,?)",id,categoryId,sku,name,description,price);
        if (branchId!=null) {
            java.math.BigDecimal minimum = minimumQuantity == null ? java.math.BigDecimal.ZERO : minimumQuantity;
            jdbc.update("INSERT INTO branch_inventory(branch_id,product_id,minimum_quantity) VALUES(?,?,?) ON CONFLICT (branch_id,product_id) DO UPDATE SET minimum_quantity=EXCLUDED.minimum_quantity,updated_at=CURRENT_TIMESTAMP",branchId,id,minimum);
        }
        return product(id,branchId).orElseThrow();
    }
    public Product updateProduct(UUID id,UUID categoryId,String sku,String name,String description,java.math.BigDecimal price,Boolean active,java.math.BigDecimal minimumQuantity,UUID branchId) {
        jdbc.update("UPDATE products SET category_id=?,sku=?,name=?,description=?,unit_price=?,active=COALESCE(?,active),updated_at=CURRENT_TIMESTAMP WHERE id=?",categoryId,sku,name,description,price,active,id);
        if (branchId!=null && minimumQuantity!=null) {
            jdbc.update("INSERT INTO branch_inventory(branch_id,product_id,minimum_quantity) VALUES(?,?,?) ON CONFLICT (branch_id,product_id) DO UPDATE SET minimum_quantity=EXCLUDED.minimum_quantity,updated_at=CURRENT_TIMESTAMP",branchId,id,minimumQuantity);
        }
        return product(id,branchId).orElseThrow();
    }
    public void ensureProduct(UUID id) { if (!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM products WHERE id=?)",Boolean.class,id))) throw new CatalogueNotFoundException("Product",id); }
    private Category mapCategory(java.sql.ResultSet rs,int row) throws SQLException { return new Category(rs.getObject("id",UUID.class),rs.getString("name"),rs.getString("description"),rs.getLong("product_count"),rs.getObject("created_at",OffsetDateTime.class).toInstant(),rs.getObject("updated_at",OffsetDateTime.class).toInstant()); }
    private Product product(java.sql.ResultSet rs,int row) throws SQLException { return new Product(rs.getObject("id",UUID.class),rs.getObject("category_id",UUID.class),rs.getString("category_name"),rs.getString("sku"),rs.getString("name"),rs.getString("description"),rs.getBigDecimal("unit_price"),rs.getBigDecimal("quantity_on_hand"),rs.getBigDecimal("minimum_quantity"),rs.getBoolean("active"),rs.getObject("created_at",OffsetDateTime.class).toInstant(),rs.getObject("updated_at",OffsetDateTime.class).toInstant()); }
}
