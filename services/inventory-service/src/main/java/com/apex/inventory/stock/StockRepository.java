package com.apex.inventory.stock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
@Repository public class StockRepository {
 private final JdbcTemplate jdbc; public StockRepository(JdbcTemplate jdbc){this.jdbc=jdbc;}
 public Optional<ProductStock> lockOrCreate(UUID branchId,UUID productId){
  jdbc.update("INSERT INTO branch_inventory(branch_id,product_id) SELECT ?,p.id FROM products p WHERE p.id=? AND p.active ON CONFLICT(branch_id,product_id) DO NOTHING",branchId,productId);
  return jdbc.query("SELECT p.id,p.sku,p.name,bi.quantity_on_hand,bi.minimum_quantity FROM products p JOIN branch_inventory bi ON bi.product_id=p.id WHERE p.id=? AND bi.branch_id=? AND p.active FOR UPDATE OF bi",(rs,n)->new ProductStock(rs.getObject("id",UUID.class),rs.getString("sku"),rs.getString("name"),rs.getBigDecimal("quantity_on_hand"),rs.getBigDecimal("minimum_quantity")),productId,branchId).stream().findFirst();
 }
 public void updateQuantity(UUID branchId,UUID productId,BigDecimal quantity){jdbc.update("UPDATE branch_inventory SET quantity_on_hand=?,updated_at=CURRENT_TIMESTAMP WHERE branch_id=? AND product_id=?",quantity,branchId,productId);}
 public StockMovement insertMovement(UUID branchId,String branchName,UUID productId,String sku,String productName,UUID actorId,MovementType type,BigDecimal delta,BigDecimal before,BigDecimal after,String reference,String reason){
  UUID id=UUID.randomUUID(); jdbc.update("INSERT INTO stock_movements(id,branch_id,product_id,performed_by_user_id,movement_type,quantity_delta,quantity_before,quantity_after,reference,reason) VALUES(?,?,?,?,?,?,?,?,?,?)",id,branchId,productId,actorId,type.name(),delta,before,after,reference,reason);
  return jdbc.query("SELECT sm.id,sm.branch_id,? branch_name,sm.product_id,p.sku,p.name product_name,sm.performed_by_user_id,u.display_name performed_by,sm.movement_type,sm.quantity_delta,sm.quantity_before,sm.quantity_after,sm.reference,sm.reason,sm.occurred_at FROM stock_movements sm JOIN products p ON p.id=sm.product_id JOIN users u ON u.id=sm.performed_by_user_id WHERE sm.id=?",this::mapMovement,branchName,id).getFirst();
 }
 public void addThresholdEvent(UUID productId,UUID branchId,String branchCode,String eventId,String status,BigDecimal quantity,BigDecimal minimum,StockMovement movement){
  UUID id=UUID.fromString(eventId);
  jdbc.update("INSERT INTO outbox_events(id,event_type,aggregate_id,payload) VALUES(?,'STOCK_THRESHOLD_TRANSITION',?,jsonb_build_object('eventId',?,'eventType','STOCK_THRESHOLD_TRANSITION','branchId',?,'branchCode',?,'productId',?,'sku',?,'productName',?,'status',?,'quantityOnHand',?,'minimumQuantity',?,'movementId',?,'movementType',?,'quantityDelta',?,'performedByUserId',?,'reason',?,'reference',?::text,'recipientUserIds',COALESCE((SELECT jsonb_agg(DISTINCT u.id::text) FROM users u WHERE u.enabled AND (EXISTS (SELECT 1 FROM user_branches ub WHERE ub.user_id=u.id AND ub.branch_id=?) OR EXISTS (SELECT 1 FROM user_roles ur JOIN roles r ON r.id=ur.role_id WHERE ur.user_id=u.id AND r.name='SYSTEM_ADMINISTRATOR'))), '[]'::jsonb),'occurredAt',CURRENT_TIMESTAMP))",id,productId,id.toString(),branchId,branchCode,productId,movement.sku(),movement.productName(),status,quantity,minimum,movement.id(),movement.movementType().name(),movement.quantityDelta(),movement.performedByUserId(),movement.reason(),movement.reference(),branchId);
 }
 public List<StockMovement> movements(UUID branchId,UUID productId,int limit){String sql="SELECT sm.id,sm.branch_id,b.name branch_name,sm.product_id,p.sku,p.name product_name,sm.performed_by_user_id,u.display_name performed_by,sm.movement_type,sm.quantity_delta,sm.quantity_before,sm.quantity_after,sm.reference,sm.reason,sm.occurred_at FROM stock_movements sm JOIN branches b ON b.id=sm.branch_id JOIN products p ON p.id=sm.product_id JOIN users u ON u.id=sm.performed_by_user_id WHERE sm.branch_id=?";if(productId!=null){sql+=" AND sm.product_id=? ORDER BY sm.occurred_at DESC,sm.id DESC LIMIT ?";return jdbc.query(sql,this::mapMovement,branchId,productId,limit);}sql+=" ORDER BY sm.occurred_at DESC,sm.id DESC LIMIT ?";return jdbc.query(sql,this::mapMovement,branchId,limit);}
 public record ProductStock(UUID id,String sku,String name,BigDecimal quantity,BigDecimal minimum){}
 private StockMovement mapMovement(java.sql.ResultSet rs,int row)throws SQLException{return new StockMovement(rs.getObject("id",UUID.class),rs.getObject("branch_id",UUID.class),rs.getString("branch_name"),rs.getObject("product_id",UUID.class),rs.getString("sku"),rs.getString("product_name"),rs.getObject("performed_by_user_id",UUID.class),rs.getString("performed_by"),MovementType.valueOf(rs.getString("movement_type")),rs.getBigDecimal("quantity_delta"),rs.getBigDecimal("quantity_before"),rs.getBigDecimal("quantity_after"),rs.getString("reference"),rs.getString("reason"),rs.getObject("occurred_at",OffsetDateTime.class).toInstant());}
}
