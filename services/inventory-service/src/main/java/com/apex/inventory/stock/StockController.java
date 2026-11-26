package com.apex.inventory.stock;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/v1/stock-movements") public class StockController {
 private final StockService service;public StockController(StockService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public StockResult record(@AuthenticationPrincipal Jwt principal,@RequestHeader(value="X-Branch-Id",required=false) UUID branchId,@RequestBody StockRequests.RecordMovement request){return service.record(userId(principal),admin(principal),branchId,request);}
 @GetMapping public List<StockMovement> movements(@AuthenticationPrincipal Jwt principal,@RequestHeader(value="X-Branch-Id",required=false) UUID branchId,@RequestParam(required=false) UUID productId,@RequestParam(defaultValue="100") int limit){return service.movements(userId(principal),admin(principal),branchId,productId,limit);}
 private UUID userId(Jwt jwt){return UUID.fromString(jwt.getSubject());}private boolean admin(Jwt jwt){List<String> roles=jwt.getClaimAsStringList("roles");return roles!=null&&roles.contains("SYSTEM_ADMINISTRATOR");}
}
