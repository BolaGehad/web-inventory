package com.apex.inventory.report;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ReportController {
    private final ReportService service;
    public ReportController(ReportService service) { this.service=service; }
    @GetMapping("/dashboard/summary")
    public Map<String,Object> dashboard(@AuthenticationPrincipal Jwt principal,@RequestHeader(value="X-Branch-Id",required=false) UUID branchId) {
        return service.dashboard(userId(principal),admin(principal),branchId);
    }
    @GetMapping("/reports")
    @PreAuthorize("hasAnyRole('INVENTORY_MANAGER','SYSTEM_ADMINISTRATOR')")
    public Map<String,Object> report(@AuthenticationPrincipal Jwt principal,@RequestHeader(value="X-Branch-Id",required=false) UUID branchId,
            @RequestParam(defaultValue="30") int days,@RequestParam(defaultValue="week") String bucket,@RequestParam(defaultValue="60") int deadStockDays) {
        return service.report(userId(principal),admin(principal),branchId,days,bucket,deadStockDays);
    }
    private UUID userId(Jwt jwt){return UUID.fromString(jwt.getSubject());}
    private boolean admin(Jwt jwt){List<String> roles=jwt.getClaimAsStringList("roles");return roles!=null&&roles.contains("SYSTEM_ADMINISTRATOR");}
}
