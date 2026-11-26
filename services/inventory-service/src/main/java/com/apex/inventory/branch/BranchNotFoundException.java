package com.apex.inventory.branch;

import java.util.UUID;

public class BranchNotFoundException extends RuntimeException {
    public BranchNotFoundException(UUID branchId) {
        super("Branch not found: " + branchId);
    }
}
