package com.apex.inventory.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class InventoryUserRepository {
    private static final String FIND_BY_EMAIL = """
            SELECT u.id, u.email, u.password_hash, u.display_name, u.enabled, r.name AS role_name
            FROM users u
            LEFT JOIN user_roles ur ON ur.user_id = u.id
            LEFT JOIN roles r ON r.id = ur.role_id
            WHERE LOWER(u.email) = ?
            ORDER BY r.name
            """;

    private final JdbcTemplate jdbcTemplate;

    public InventoryUserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<InventoryUser> findByEmail(String normalizedEmail) {
        List<UserRoleRow> rows = jdbcTemplate.query(FIND_BY_EMAIL, (resultSet, rowNumber) -> new UserRoleRow(
                resultSet.getObject("id", UUID.class),
                resultSet.getString("email"),
                resultSet.getString("password_hash"),
                resultSet.getString("display_name"),
                resultSet.getBoolean("enabled"),
                resultSet.getString("role_name")), normalizedEmail);

        if (rows.isEmpty()) {
            return Optional.empty();
        }

        UserRoleRow first = rows.getFirst();
        List<String> roles = new ArrayList<>();
        rows.stream().map(UserRoleRow::roleName).filter(role -> role != null).forEach(roles::add);
        return Optional.of(new InventoryUser(
                first.id(), first.email(), first.passwordHash(), first.displayName(), first.enabled(), List.copyOf(roles)));
    }

    private record UserRoleRow(
            UUID id,
            String email,
            String passwordHash,
            String displayName,
            boolean enabled,
            String roleName) {
    }
}
