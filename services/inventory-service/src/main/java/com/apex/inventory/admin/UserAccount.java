package com.apex.inventory.admin;

import java.util.List;
import java.util.UUID;

public record UserAccount(UUID id, String displayName, String email, boolean enabled,
                          List<String> roles, List<UserAccount.BranchAssignment> branches) {
    public record BranchAssignment(UUID id, String code, String name) {}
}
