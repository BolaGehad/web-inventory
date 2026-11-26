package com.apex.inventory.catalogue;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/api/v1")
public class CatalogueController {
    private final CatalogueService service;
    public CatalogueController(CatalogueService service){this.service=service;}
    @GetMapping("/categories") public List<Category> categories(){return service.categories();}
    @PostMapping("/categories") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAnyRole('INVENTORY_MANAGER','SYSTEM_ADMINISTRATOR')")
    public Category createCategory(@RequestBody CatalogueRequests.CreateCategory request){return service.createCategory(request);}
    @PatchMapping("/categories/{id}") @PreAuthorize("hasAnyRole('INVENTORY_MANAGER','SYSTEM_ADMINISTRATOR')")
    public Category updateCategory(@PathVariable UUID id,@RequestBody CatalogueRequests.UpdateCategory request){return service.updateCategory(id,request);}
    @GetMapping("/products") public List<Product> products(@AuthenticationPrincipal Jwt principal,@RequestHeader(value="X-Branch-Id",required=false) UUID branchId,@RequestParam(required=false) String search,@RequestParam(defaultValue="false") boolean includeInactive){return service.products(userId(principal),admin(principal),branchId,search,includeInactive);}
    @GetMapping("/products/{id}") public Product product(@AuthenticationPrincipal Jwt principal,@RequestHeader(value="X-Branch-Id",required=false) UUID branchId,@PathVariable UUID id){return service.product(userId(principal),admin(principal),branchId,id);}
    @PostMapping("/products") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasAnyRole('INVENTORY_MANAGER','SYSTEM_ADMINISTRATOR')")
    public Product createProduct(@AuthenticationPrincipal Jwt principal,@RequestHeader(value="X-Branch-Id",required=false) UUID branchId,@RequestBody CatalogueRequests.CreateProduct request){return service.createProduct(userId(principal),admin(principal),branchId,request);}
    @PatchMapping("/products/{id}") @PreAuthorize("hasAnyRole('INVENTORY_MANAGER','SYSTEM_ADMINISTRATOR')")
    public Product updateProduct(@AuthenticationPrincipal Jwt principal,@RequestHeader(value="X-Branch-Id") UUID branchId,@PathVariable UUID id,@RequestBody CatalogueRequests.UpdateProduct request){return service.updateProduct(userId(principal),admin(principal),branchId,id,request);}
    private UUID userId(Jwt jwt){return UUID.fromString(jwt.getSubject());}
    private boolean admin(Jwt jwt){List<String> roles=jwt.getClaimAsStringList("roles");return roles!=null&&roles.contains("SYSTEM_ADMINISTRATOR");}
}
