package com.apex.inventory.branch;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public final class BranchRules {
    private static final Pattern CODE = Pattern.compile("[A-Z0-9][A-Z0-9_-]{1,31}");

    private BranchRules() {
    }

    public static String normalizeCode(String code) {
        if (code == null) {
            throw new IllegalArgumentException("Branch code is required");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (!CODE.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Branch code must be 2-32 letters, numbers, underscores, or hyphens");
        }
        return normalized;
    }

    public static String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Branch name is required");
        }
        String normalized = name.trim();
        if (normalized.length() > 120) {
            throw new IllegalArgumentException("Branch name must be at most 120 characters");
        }
        return normalized;
    }

    public static String normalizeAddress(String address) {
        if (address == null || address.isBlank()) {
            return null;
        }
        String normalized = address.trim();
        if (normalized.length() > 300) {
            throw new IllegalArgumentException("Branch address must be at most 300 characters");
        }
        return normalized;
    }

    public static List<UUID> normalizeBranchIds(List<UUID> branchIds) {
        if (branchIds == null) {
            throw new IllegalArgumentException("Branch IDs are required");
        }
        if (branchIds.stream().anyMatch(id -> id == null)) {
            throw new IllegalArgumentException("Branch IDs cannot contain null values");
        }
        if (new HashSet<>(branchIds).size() != branchIds.size()) {
            throw new IllegalArgumentException("Branch IDs must be unique");
        }
        return List.copyOf(branchIds);
    }
}
