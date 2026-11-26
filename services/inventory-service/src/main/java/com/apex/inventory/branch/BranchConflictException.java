package com.apex.inventory.branch;

public class BranchConflictException extends RuntimeException {
    public BranchConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
