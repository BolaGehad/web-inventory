package com.apex.inventory.branch;

import java.util.List;
import java.util.UUID;

public final class BranchRequests {
    private BranchRequests() {
    }

    public record CreateBranch(String code, String name, String address) {
    }

    public record UpdateBranch(String name, String address, Boolean active) {
    }

    public record ReplaceUserBranches(List<UUID> branchIds) {
    }
}
