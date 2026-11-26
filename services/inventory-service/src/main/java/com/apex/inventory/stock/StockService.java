package com.apex.inventory.stock;
import com.apex.inventory.branch.Branch;
import com.apex.inventory.branch.BranchService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
@Service public class StockService {
 private final StockRepository repository; private final BranchService branches;
 public StockService(StockRepository repository,BranchService branches){this.repository=repository;this.branches=branches;}
 @Transactional public StockResult record(UUID actorId,boolean admin,UUID branchId,StockRequests.RecordMovement request){
  if(request==null)throw new IllegalArgumentException("Movement request is required"); UUID productId=request.productId();if(productId==null)throw new IllegalArgumentException("Product is required");
  MovementType type=request.movementType();BigDecimal delta=StockRules.delta(type,request.quantity());String reference=StockRules.reference(request.reference());String reason=StockRules.reason(request.reason(),type);
  Branch branch=branches.requireActiveBranch(actorId,admin,branchId);StockRepository.ProductStock product=repository.lockOrCreate(branch.id(),productId).orElseThrow(()->new StockNotFoundException(productId));
  BigDecimal before=product.quantity(),after=StockRules.after(before,delta);String oldStatus=StockRules.threshold(before,product.minimum()),newStatus=StockRules.threshold(after,product.minimum());
  repository.updateQuantity(branch.id(),productId,after);StockMovement movement=repository.insertMovement(branch.id(),branch.name(),productId,product.sku(),product.name(),actorId,type,delta,before,after,reference,reason);
  if(!newStatus.equals(oldStatus)&&!newStatus.equals("IN_STOCK"))repository.addThresholdEvent(productId,branch.id(),branch.code(),UUID.randomUUID().toString(),newStatus,after,product.minimum(),movement);
  return new StockResult(productId,product.sku(),product.name(),branch.id(),before,delta,after,product.minimum(),movement);
 }
 @Transactional(readOnly=true) public List<StockMovement> movements(UUID actorId,boolean admin,UUID branchId,UUID productId,int limit){Branch branch=branches.requireActiveBranch(actorId,admin,branchId);if(limit<1||limit>200)throw new IllegalArgumentException("Limit must be between 1 and 200");return repository.movements(branch.id(),productId,limit);}
}
