package com.apex.inventory.branch;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/branches")
public class BranchController {
    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @GetMapping
    public List<Branch> listBranches(
            @AuthenticationPrincipal Jwt principal,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return branchService.listBranches(userId(principal), isAdministrator(principal), includeInactive);
    }

    @GetMapping("/{branchId}")
    public Branch getBranch(@AuthenticationPrincipal Jwt principal, @PathVariable UUID branchId) {
        return branchService.getBranch(userId(principal), isAdministrator(principal), branchId);
    }

    @PostMapping
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public Branch createBranch(@RequestBody BranchRequests.CreateBranch request) {
        return branchService.createBranch(request);
    }

    @PatchMapping("/{branchId}")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    public Branch updateBranch(
            @PathVariable UUID branchId, @RequestBody BranchRequests.UpdateBranch request) {
        return branchService.updateBranch(branchId, request);
    }

    static UUID userId(Jwt principal) {
        return UUID.fromString(principal.getSubject());
    }

    static boolean isAdministrator(Jwt principal) {
        List<String> roles = principal.getClaimAsStringList("roles");
        return roles != null && roles.contains("SYSTEM_ADMINISTRATOR");
    }
}
