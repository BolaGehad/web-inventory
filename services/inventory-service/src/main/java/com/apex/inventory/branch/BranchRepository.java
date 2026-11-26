package com.apex.inventory.branch;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class BranchRepository {
    private static final String COLUMNS = "b.id, b.code, b.name, b.address, b.active, b.created_at, b.updated_at";
    private static final String FROM_BRANCHES = "SELECT " + COLUMNS + " FROM branches b ";

    private final JdbcTemplate jdbcTemplate;

    public BranchRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Branch> findAccessible(UUID userId, boolean includeInactive) {
        return jdbcTemplate.query(FROM_BRANCHES + "JOIN user_branches ub ON ub.branch_id = b.id "
                        + "WHERE ub.user_id = ? AND (? OR b.active) ORDER BY LOWER(b.name), b.id",
                BranchRepository::mapBranch, userId, includeInactive);
    }

    public List<Branch> findAll(boolean includeInactive) {
        return jdbcTemplate.query(FROM_BRANCHES + "WHERE (? OR b.active) ORDER BY LOWER(b.name), b.id",
                BranchRepository::mapBranch, includeInactive);
    }

    public Optional<Branch> findById(UUID branchId) {
        return jdbcTemplate.query(FROM_BRANCHES + "WHERE b.id = ?", BranchRepository::mapBranch, branchId)
                .stream().findFirst();
    }

    public Optional<Branch> findAccessibleById(UUID userId, UUID branchId) {
        return jdbcTemplate.query(FROM_BRANCHES + "JOIN user_branches ub ON ub.branch_id = b.id "
                        + "WHERE ub.user_id = ? AND b.id = ? AND b.active",
                BranchRepository::mapBranch, userId, branchId).stream().findFirst();
    }

    public Branch create(UUID branchId, String code, String name, String address) {
        jdbcTemplate.update("INSERT INTO branches (id, code, name, address) VALUES (?, ?, ?, ?)",
                branchId, code, name, address);
        return findById(branchId).orElseThrow(() -> new IllegalStateException("Created branch disappeared"));
    }

    public Branch update(UUID branchId, String name, String address, boolean active) {
        jdbcTemplate.update("UPDATE branches SET name = ?, address = ?, active = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE id = ?", name, address, active, branchId);
        return findById(branchId).orElseThrow(() -> new BranchNotFoundException(branchId));
    }

    public boolean userExists(UUID userId) {
        Boolean exists = jdbcTemplate.queryForObject("SELECT EXISTS (SELECT 1 FROM users WHERE id = ?)",
                Boolean.class, userId);
        return Boolean.TRUE.equals(exists);
    }

    public List<String> userRoles(UUID userId) {
        return jdbcTemplate.queryForList("""
                SELECT r.name FROM user_roles ur
                JOIN roles r ON r.id = ur.role_id
                WHERE ur.user_id = ? ORDER BY r.name
                """, String.class, userId);
    }

    public Set<UUID> findActiveBranchIds(List<UUID> branchIds) {
        if (branchIds.isEmpty()) {
            return Set.of();
        }
        String placeholders = branchIds.stream().map(ignored -> "?").collect(Collectors.joining(","));
        return Set.copyOf(jdbcTemplate.queryForList(
                "SELECT id FROM branches WHERE active AND id IN (" + placeholders + ")", UUID.class,
                branchIds.toArray()));
    }

    public void replaceAssignments(UUID userId, UUID assignedByUserId, List<UUID> branchIds) {
        jdbcTemplate.update("DELETE FROM user_branches WHERE user_id = ?", userId);
        if (branchIds.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate("""
                INSERT INTO user_branches (user_id, branch_id, assigned_by_user_id)
                VALUES (?, ?, ?)
                """, branchIds, branchIds.size(), (PreparedStatement statement, UUID branchId) -> {
            statement.setObject(1, userId);
            statement.setObject(2, branchId);
            statement.setObject(3, assignedByUserId);
        });
    }

    public List<Branch> findAssignments(UUID userId) {
        return findAccessible(userId, true);
    }

    private static Branch mapBranch(java.sql.ResultSet resultSet, int rowNumber) throws SQLException {
        OffsetDateTime createdAt = resultSet.getObject("created_at", OffsetDateTime.class);
        OffsetDateTime updatedAt = resultSet.getObject("updated_at", OffsetDateTime.class);
        return new Branch(resultSet.getObject("id", UUID.class), resultSet.getString("code"),
                resultSet.getString("name"), resultSet.getString("address"), resultSet.getBoolean("active"),
                createdAt.toInstant(), updatedAt.toInstant());
    }
}
