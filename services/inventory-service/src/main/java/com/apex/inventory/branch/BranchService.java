package com.apex.inventory.branch;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class BranchService {
    private static final String STAFF_ROLE = "INVENTORY_STAFF";
    private static final String MANAGER_ROLE = "INVENTORY_MANAGER";

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    @Transactional(readOnly = true)
    public List<Branch> listBranches(UUID actorUserId, boolean administrator, boolean includeInactive) {
        if (includeInactive && !administrator) {
            throw new AccessDeniedException("Only system administrators can view inactive branches");
        }
        return administrator
                ? branchRepository.findAll(includeInactive)
                : branchRepository.findAccessible(actorUserId, false);
    }

    @Transactional(readOnly = true)
    public Branch getBranch(UUID actorUserId, boolean administrator, UUID branchId) {
        return (administrator
                ? branchRepository.findById(branchId)
                : branchRepository.findAccessibleById(actorUserId, branchId))
                .orElseThrow(() -> new BranchNotFoundException(branchId));
    }

    @Transactional
    public Branch createBranch(BranchRequests.CreateBranch request) {
        if (request == null) {
            throw new IllegalArgumentException("Branch request is required");
        }
        String code = BranchRules.normalizeCode(request.code());
        String name = BranchRules.normalizeName(request.name());
        String address = BranchRules.normalizeAddress(request.address());
        try {
            return branchRepository.create(UUID.randomUUID(), code, name, address);
        } catch (DataIntegrityViolationException exception) {
            throw new BranchConflictException("A branch with this code or name already exists", exception);
        }
    }

    @Transactional
    public Branch updateBranch(UUID branchId, BranchRequests.UpdateBranch request) {
        if (request == null || (request.name() == null && request.address() == null && request.active() == null)) {
            throw new IllegalArgumentException("At least one branch field must be provided");
        }
        Branch current = branchRepository.findById(branchId)
                .orElseThrow(() -> new BranchNotFoundException(branchId));
        String name = request.name() == null ? current.name() : BranchRules.normalizeName(request.name());
        String address = request.address() == null ? current.address() : BranchRules.normalizeAddress(request.address());
        boolean active = request.active() == null ? current.active() : request.active();
        try {
            return branchRepository.update(branchId, name, address, active);
        } catch (DataIntegrityViolationException exception) {
            throw new BranchConflictException("A branch with this name already exists", exception);
        }
    }

    @Transactional
    public List<Branch> replaceUserBranches(
            UUID targetUserId, UUID assignedByUserId, BranchRequests.ReplaceUserBranches request) {
        if (request == null) {
            throw new IllegalArgumentException("Branch assignment request is required");
        }
        if (!branchRepository.userExists(targetUserId)) {
            throw new InventoryUserNotFoundException(targetUserId);
        }

        List<UUID> branchIds = BranchRules.normalizeBranchIds(request.branchIds());
        Set<UUID> activeBranchIds = branchRepository.findActiveBranchIds(branchIds);
        if (activeBranchIds.size() != branchIds.size()) {
            throw new IllegalArgumentException("Every assigned branch must exist and be active");
        }

        List<String> roles = branchRepository.userRoles(targetUserId);
        boolean branchScopedUser = roles.contains(STAFF_ROLE) || roles.contains(MANAGER_ROLE);
        boolean globalAdministrator = roles.contains("SYSTEM_ADMINISTRATOR");
        if (branchScopedUser && !globalAdministrator && branchIds.isEmpty()) {
            throw new IllegalArgumentException("Inventory staff and managers must have at least one branch assignment");
        }

        branchRepository.replaceAssignments(targetUserId, assignedByUserId, branchIds);
        return branchRepository.findAssignments(targetUserId);
    }

    @Transactional(readOnly = true)
    public Branch requireActiveBranch(UUID actorUserId, boolean administrator, UUID branchId) {
        if (branchId == null) {
            throw new IllegalArgumentException("X-Branch-Id is required for branch-scoped inventory data");
        }
        return (administrator
                ? branchRepository.findById(branchId).filter(Branch::active)
                : branchRepository.findAccessibleById(actorUserId, branchId))
                .orElseThrow(() -> new BranchNotFoundException(branchId));
    }
}
