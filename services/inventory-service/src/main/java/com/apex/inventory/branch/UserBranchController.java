package com.apex.inventory.branch;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserBranchController {
    private final BranchService branchService;

    public UserBranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @PutMapping("/{userId}/branches")
    @PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
    @ResponseStatus(HttpStatus.OK)
    public List<Branch> replaceUserBranches(
            @AuthenticationPrincipal Jwt principal,
            @PathVariable UUID userId,
            @RequestBody BranchRequests.ReplaceUserBranches request) {
        return branchService.replaceUserBranches(userId, BranchController.userId(principal), request);
    }
}
