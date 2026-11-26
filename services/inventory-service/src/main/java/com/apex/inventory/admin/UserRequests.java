package com.apex.inventory.admin;

import java.util.List;
import java.util.UUID;

public final class UserRequests {
    private UserRequests() {}
    public record CreateUser(String displayName, String email, String password, String role, List<UUID> branchIds) {}
    public record UpdateUser(String displayName, String role, Boolean enabled, List<UUID> branchIds) {}
}
