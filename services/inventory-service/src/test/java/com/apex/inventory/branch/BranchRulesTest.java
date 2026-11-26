package com.apex.inventory.branch;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BranchRulesTest {
    @Test
    void normalizesBranchCodeAndNameAndAllowsAnEmptyAddress() {
        assertEquals("CAIRO-01", BranchRules.normalizeCode(" cairo-01 "));
        assertEquals("Downtown", BranchRules.normalizeName(" Downtown "));
        assertEquals(null, BranchRules.normalizeAddress("  "));
    }

    @Test
    void rejectsInvalidCodeAndBlankName() {
        assertThrows(IllegalArgumentException.class, () -> BranchRules.normalizeCode("A"));
        assertThrows(IllegalArgumentException.class, () -> BranchRules.normalizeCode("CAIRO/01"));
        assertThrows(IllegalArgumentException.class, () -> BranchRules.normalizeName("  "));
    }

    @Test
    void branchAssignmentIdsMustBePresentAndUnique() {
        UUID branchId = UUID.randomUUID();
        assertEquals(List.of(branchId), BranchRules.normalizeBranchIds(List.of(branchId)));
        assertThrows(IllegalArgumentException.class, () -> BranchRules.normalizeBranchIds(null));
        assertThrows(IllegalArgumentException.class,
                () -> BranchRules.normalizeBranchIds(List.of(branchId, branchId)));
        assertThrows(IllegalArgumentException.class,
                () -> BranchRules.normalizeBranchIds(java.util.Arrays.asList(branchId, null)));
    }
}
