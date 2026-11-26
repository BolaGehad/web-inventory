package com.apex.inventory.branch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BranchServiceTest {
    private BranchRepository repository;
    private BranchService service;

    @BeforeEach
    void setUp() {
        repository = mock(BranchRepository.class);
        service = new BranchService(repository);
    }

    @Test
    void branchOutsideTheUsersAssignmentIsConcealedAsNotFound() {
        UUID userId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        when(repository.findAccessibleById(userId, branchId)).thenReturn(Optional.empty());

        assertThrows(BranchNotFoundException.class, () -> service.getBranch(userId, false, branchId));
        verify(repository).findAccessibleById(userId, branchId);
        verify(repository, never()).findById(branchId);
    }

    @Test
    void staffCannotBeLeftWithoutAnActiveBranchAssignment() {
        UUID userId = UUID.randomUUID();
        when(repository.userExists(userId)).thenReturn(true);
        when(repository.userRoles(userId)).thenReturn(List.of("INVENTORY_STAFF"));
        when(repository.findActiveBranchIds(List.of())).thenReturn(Set.of());

        assertThrows(IllegalArgumentException.class, () -> service.replaceUserBranches(
                userId, UUID.randomUUID(), new BranchRequests.ReplaceUserBranches(List.of())));
        verify(repository, never()).replaceAssignments(any(), any(), any());
    }

    @Test
    void assignmentToInactiveOrUnknownBranchIsRejectedBeforeExistingMembershipsAreChanged() {
        UUID userId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        when(repository.userExists(userId)).thenReturn(true);
        when(repository.userRoles(userId)).thenReturn(List.of("INVENTORY_MANAGER"));
        when(repository.findActiveBranchIds(List.of(branchId))).thenReturn(Set.of());

        assertThrows(IllegalArgumentException.class, () -> service.replaceUserBranches(
                userId, UUID.randomUUID(), new BranchRequests.ReplaceUserBranches(List.of(branchId))));
        verify(repository, never()).replaceAssignments(any(), any(), any());
    }
}
