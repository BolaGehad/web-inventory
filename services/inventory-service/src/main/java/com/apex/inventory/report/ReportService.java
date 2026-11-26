package com.apex.inventory.report;

import com.apex.inventory.branch.BranchService;
import org.springframework.stereotype.Service;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ReportService {
    private final ReportRepository repository;
    private final BranchService branches;
    public ReportService(ReportRepository repository, BranchService branches) { this.repository=repository; this.branches=branches; }

    public Map<String,Object> dashboard(UUID userId, boolean admin, UUID branchId) {
        UUID scope = resolveScope(userId,admin,branchId);
        Map<String,Object> result = new LinkedHashMap<>(repository.dashboard(scope));
        result.put("branchId", scope);
        result.put("replenishment", repository.latestReplenishment(scope,5));
        result.put("recentMovements", repository.latestMovements(scope,5));
        result.put("asOf", OffsetDateTime.now().toString());
        return result;
    }

    public Map<String,Object> report(UUID userId, boolean admin, UUID branchId, int days, String bucket, int deadStockDays) {
        if(days<1||days>365) throw new IllegalArgumentException("days must be between 1 and 365");
        if(deadStockDays<1||deadStockDays>3650) throw new IllegalArgumentException("deadStockDays must be between 1 and 3650");
        if(!"day".equals(bucket)&&!"week".equals(bucket)) throw new IllegalArgumentException("bucket must be day or week");
        UUID scope=resolveScope(userId,admin,branchId);
        var valuation=repository.valuation(scope);
        var replenishment=repository.replenishment(scope,100);
        var deadStock=repository.deadStock(scope,deadStockDays,100);
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("branchId",scope); result.put("days",days); result.put("deadStockDays",deadStockDays);
        result.put("summary",repository.dashboard(scope)); result.put("movementTrend",repository.movementTrend(scope,days,bucket));
        result.put("valuationByCategory",valuation); result.put("replenishment",replenishment); result.put("deadStock",deadStock);
        result.put("inventoryValue",valuation.stream().map(row->(java.math.BigDecimal)row.get("valuation")).reduce(java.math.BigDecimal.ZERO,java.math.BigDecimal::add));
        result.put("deadStockValue",deadStock.stream().map(row->(java.math.BigDecimal)row.get("inventoryValue")).reduce(java.math.BigDecimal.ZERO,java.math.BigDecimal::add));
        result.put("asOf",OffsetDateTime.now().toString()); return result;
    }

    private UUID resolveScope(UUID userId,boolean admin,UUID branchId) {
        if(branchId==null&&admin) return null;
        return branches.requireActiveBranch(userId,admin,branchId).id();
    }
}
