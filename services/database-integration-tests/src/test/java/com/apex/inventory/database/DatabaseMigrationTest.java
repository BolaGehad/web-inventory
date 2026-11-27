package com.apex.inventory.database;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class DatabaseMigrationTest {
    private static final String ADMIN_USERNAME = "postgres";
    private static final String ADMIN_PASSWORD = "postgres-test-password";
    private static final String INVENTORY_USERNAME = "inventory_app";
    private static final String INVENTORY_PASSWORD = "inventory-test-password";
    private static final String NOTIFICATION_USERNAME = "notification_app";
    private static final String NOTIFICATION_PASSWORD = "notification-test-password";

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("postgres")
                    .withUsername(ADMIN_USERNAME)
                    .withPassword(ADMIN_PASSWORD);

    @BeforeAll
    static void provisionAndMigrateTheOwnedDatabases() throws SQLException {
        try (Connection admin = DriverManager.getConnection(POSTGRES.getJdbcUrl(), ADMIN_USERNAME, ADMIN_PASSWORD);
             Statement statement = admin.createStatement()) {
            statement.execute("CREATE ROLE inventory_app LOGIN PASSWORD '" + INVENTORY_PASSWORD + "'");
            statement.execute("CREATE DATABASE inventory_db OWNER inventory_app");
            statement.execute("REVOKE CONNECT ON DATABASE inventory_db FROM PUBLIC");
            statement.execute("CREATE DATABASE legacy_inventory_db OWNER inventory_app");

            statement.execute("CREATE ROLE notification_app LOGIN PASSWORD '" + NOTIFICATION_PASSWORD + "'");
            statement.execute("GRANT CONNECT ON DATABASE inventory_db TO notification_app");
        }

        try (Connection dbAdmin = DriverManager.getConnection(databaseUrl("inventory_db"), ADMIN_USERNAME, ADMIN_PASSWORD);
             Statement statement = dbAdmin.createStatement()) {
            statement.execute("REVOKE ALL ON SCHEMA public FROM PUBLIC");
            statement.execute("GRANT USAGE, CREATE ON SCHEMA public TO inventory_app");
            statement.execute("CREATE SCHEMA IF NOT EXISTS notification AUTHORIZATION notification_app");
            statement.execute("ALTER ROLE notification_app IN DATABASE inventory_db SET search_path TO notification");
        }

        Flyway.configure()
                .dataSource(databaseUrl("inventory_db"), INVENTORY_USERNAME, INVENTORY_PASSWORD)
                .locations("classpath:db/migration/inventory")
                .load()
                .migrate();

        Flyway.configure()
                .dataSource(databaseUrl("legacy_inventory_db"), INVENTORY_USERNAME, INVENTORY_PASSWORD)
                .locations("classpath:db/migration/inventory")
                .target(MigrationVersion.fromVersion("2"))
                .load()
                .migrate();
        seedLegacyInventory();
        Flyway.configure()
                .dataSource(databaseUrl("legacy_inventory_db"), INVENTORY_USERNAME, INVENTORY_PASSWORD)
                .locations("classpath:db/migration/inventory")
                .load()
                .migrate();

        Flyway.configure()
                .dataSource(databaseUrl("inventory_db"), NOTIFICATION_USERNAME, NOTIFICATION_PASSWORD)
                .schemas("notification")
                .locations("classpath:db/migration/notification")
                .load()
                .migrate();
    }

    @Test
    void eachMigrationSetCreatesTablesOnlyInItsOwningSchema() throws SQLException {
        Set<String> inventoryTables = tableNames(INVENTORY_USERNAME, INVENTORY_PASSWORD, "inventory_db", "public");
        assertTrue(inventoryTables.containsAll(Set.of(
                "users", "roles", "user_roles", "branches", "user_branches", "categories", "products",
                "branch_inventory", "stock_movements", "outbox_events")));
        assertFalse(inventoryTables.contains("notifications"));
        assertFalse(inventoryTables.contains("processed_events"));

        Set<String> notificationTables = tableNames(NOTIFICATION_USERNAME, NOTIFICATION_PASSWORD, "inventory_db", "notification");
        assertTrue(notificationTables.containsAll(Set.of("notifications", "processed_events")));
        assertFalse(notificationTables.contains("users"));
        assertFalse(notificationTables.contains("products"));
        assertFalse(notificationTables.contains("stock_movements"));
    }

    @Test
    void serviceCredentialsCannotAccessTheOtherServicesSchema() throws SQLException {
        try (Connection inv = inventoryConnection(); Statement st = inv.createStatement()) {
            SQLException inventoryDenied = assertThrows(
                    SQLException.class,
                    () -> st.executeQuery("SELECT COUNT(*) FROM notification.notifications"));
            assertEquals("42501", inventoryDenied.getSQLState());
        }

        try (Connection notif = notificationConnection(); Statement st = notif.createStatement()) {
            SQLException notificationDenied = assertThrows(
                    SQLException.class,
                    () -> st.executeQuery("SELECT COUNT(*) FROM public.users"));
            assertEquals("42501", notificationDenied.getSQLState());
        }
    }

    @Test
    void inventoryConstraintsRejectDuplicateSkuAndNegativeStock() throws SQLException {
        try (Connection connection = inventoryConnection()) {
            UUID categoryId = insertCategory(connection, "category-" + UUID.randomUUID());
            UUID branchId = insertBranch(
                    connection, "B-" + UUID.randomUUID().toString().substring(0, 10), "Branch " + UUID.randomUUID());
            String sku = "SKU-" + UUID.randomUUID();
            insertProduct(connection, categoryId, branchId, sku, "2.000");

            SQLException duplicateSku = assertThrows(
                    SQLException.class,
                    () -> insertProduct(connection, categoryId, branchId, sku, "3.000"));
            assertEquals("23505", duplicateSku.getSQLState());

            SQLException negativeQuantity = assertThrows(
                    SQLException.class,
                    () -> insertProduct(connection, categoryId, branchId, "SKU-" + UUID.randomUUID(), "-0.001"));
            assertEquals("23514", negativeQuantity.getSQLState());
        }
    }

    @Test
    void v3MigrationPreservesLegacyStockMovementAndStaffScope() throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                databaseUrl("legacy_inventory_db"), INVENTORY_USERNAME, INVENTORY_PASSWORD)) {
            UUID branchId;
            try (var statement = connection.prepareStatement("SELECT id FROM branches WHERE code = 'MAIN'");
                 var result = statement.executeQuery()) {
                assertTrue(result.next());
                branchId = result.getObject(1, UUID.class);
            }
            try (var statement = connection.prepareStatement("""
                    SELECT bi.quantity_on_hand, bi.minimum_quantity
                    FROM branch_inventory bi JOIN products p ON p.id = bi.product_id
                    WHERE bi.branch_id = ? AND p.sku = 'LEGACY-SKU'
                    """)) {
                statement.setObject(1, branchId);
                try (var result = statement.executeQuery()) {
                    assertTrue(result.next());
                    assertEquals(new java.math.BigDecimal("12.500"), result.getBigDecimal("quantity_on_hand"));
                    assertEquals(new java.math.BigDecimal("5.000"), result.getBigDecimal("minimum_quantity"));
                }
            }
            try (var statement = connection.prepareStatement("""
                    SELECT sm.branch_id, sm.quantity_after
                    FROM stock_movements sm JOIN products p ON p.id = sm.product_id
                    WHERE p.sku = 'LEGACY-SKU'
                    """); var result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(branchId, result.getObject("branch_id", UUID.class));
                assertEquals(new java.math.BigDecimal("12.500"), result.getBigDecimal("quantity_after"));
            }
            try (var statement = connection.prepareStatement("""
                    SELECT COUNT(*) FROM user_branches ub JOIN users u ON u.id = ub.user_id
                    WHERE u.email = 'legacy-staff@example.test' AND ub.branch_id = ?
                    """)) {
                statement.setObject(1, branchId);
                try (var result = statement.executeQuery()) {
                    assertTrue(result.next());
                    assertEquals(1, result.getInt(1));
                }
            }
            try (var statement = connection.createStatement(); var result = statement.executeQuery("""
                    SELECT COUNT(*) FROM information_schema.columns
                    WHERE table_schema = 'public' AND table_name = 'products'
                      AND column_name IN ('quantity_on_hand', 'minimum_quantity')
                    """)) {
                assertTrue(result.next());
                assertEquals(0, result.getInt(1), "stock columns must move off the shared product catalogue");
            }
        }
    }

    @Test
    void inventorySeedsCanonicalRolesAndRejectsCaseInsensitiveDuplicateEmail() throws SQLException {
        try (Connection connection = inventoryConnection();
             Statement statement = connection.createStatement();
             var result = statement.executeQuery(
                     "SELECT name FROM roles WHERE name IN "
                             + "('INVENTORY_STAFF', 'INVENTORY_MANAGER', 'SYSTEM_ADMINISTRATOR')")) {
            java.util.HashSet<String> roles = new java.util.HashSet<>();
            while (result.next()) {
                roles.add(result.getString(1));
            }
            assertEquals(Set.of("INVENTORY_STAFF", "INVENTORY_MANAGER", "SYSTEM_ADMINISTRATOR"), roles);
        }

        try (Connection connection = inventoryConnection()) {
            String email = "auth-case-" + UUID.randomUUID() + "@example.test";
            insertUser(connection, email);
            SQLException duplicateEmail = assertThrows(
                    SQLException.class,
                    () -> insertUser(connection, email.toUpperCase(java.util.Locale.ROOT)));
            assertEquals("23505", duplicateEmail.getSQLState());
        }
    }

    @Test
    void notificationIdempotencyIsScopedToEventAndRecipientAndReadIsNotResolve() throws SQLException {
        String eventId = "event-" + UUID.randomUUID();
        UUID firstRecipient = UUID.randomUUID();
        UUID secondRecipient = UUID.randomUUID();

        try (Connection connection = notificationConnection()) {
            insertNotification(connection, eventId, firstRecipient);
            insertNotification(connection, eventId, secondRecipient);

            SQLException duplicateNotification = assertThrows(
                    SQLException.class,
                    () -> insertNotification(connection, eventId, firstRecipient));
            assertEquals("23505", duplicateNotification.getSQLState());

            insertProcessedEvent(connection, eventId, firstRecipient);
            SQLException duplicateProcessing = assertThrows(
                    SQLException.class,
                    () -> insertProcessedEvent(connection, eventId, firstRecipient));
            assertEquals("23505", duplicateProcessing.getSQLState());

            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("UPDATE notifications SET is_read = TRUE, read_at = CURRENT_TIMESTAMP "
                        + "WHERE event_id = '" + eventId + "' AND recipient_user_id = '" + firstRecipient + "'");
            }
            assertEquals(false, notificationFlag(connection, eventId, firstRecipient, "is_resolved"));
            assertEquals(true, notificationFlag(connection, eventId, firstRecipient, "is_read"));
        }
    }

    @Test
    void notificationDatabaseHasNoUserForeignKeys() throws SQLException {
        try (Connection connection = notificationConnection();
             Statement statement = connection.createStatement();
             var result = statement.executeQuery(
                     "SELECT COUNT(*) FROM information_schema.table_constraints "
                             + "WHERE constraint_schema = 'notification' AND constraint_type = 'FOREIGN KEY'")) {
            assertTrue(result.next());
            assertEquals(0, result.getInt(1));
        }
    }

    private static Connection inventoryConnection() throws SQLException {
        return DriverManager.getConnection(databaseUrl("inventory_db"), INVENTORY_USERNAME, INVENTORY_PASSWORD);
    }

    private static Connection notificationConnection() throws SQLException {
        return DriverManager.getConnection(databaseUrl("inventory_db"), NOTIFICATION_USERNAME, NOTIFICATION_PASSWORD);
    }

    private static String databaseUrl(String database) {
        String serverUrl = POSTGRES.getJdbcUrl();
        return serverUrl.substring(0, serverUrl.lastIndexOf('/') + 1) + database;
    }

    private static void seedLegacyInventory() throws SQLException {
        try (Connection connection = DriverManager.getConnection(
                databaseUrl("legacy_inventory_db"), INVENTORY_USERNAME, INVENTORY_PASSWORD)) {
            UUID userId = UUID.randomUUID();
            UUID categoryId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();
            try (var statement = connection.prepareStatement(
                    "INSERT INTO users (id, email, password_hash, display_name) VALUES (?, ?, ?, ?)")) {
                statement.setObject(1, userId);
                statement.setString(2, "legacy-staff@example.test");
                statement.setString(3, "{bcrypt}not-a-real-password-hash");
                statement.setString(4, "Legacy Staff");
                statement.executeUpdate();
            }
            try (var statement = connection.prepareStatement("""
                    INSERT INTO user_roles (user_id, role_id)
                    SELECT ?, id FROM roles WHERE name = 'INVENTORY_STAFF'
                    """)) {
                statement.setObject(1, userId);
                statement.executeUpdate();
            }
            try (var statement = connection.prepareStatement("INSERT INTO categories (id, name) VALUES (?, ?)")) {
                statement.setObject(1, categoryId);
                statement.setString(2, "Legacy category");
                statement.executeUpdate();
            }
            try (var statement = connection.prepareStatement("""
                    INSERT INTO products (id, category_id, sku, name, unit_price, quantity_on_hand, minimum_quantity)
                    VALUES (?, ?, 'LEGACY-SKU', 'Legacy product', 2.50, 12.500, 5.000)
                    """)) {
                statement.setObject(1, productId);
                statement.setObject(2, categoryId);
                statement.executeUpdate();
            }
            try (var statement = connection.prepareStatement("""
                    INSERT INTO stock_movements
                        (product_id, performed_by_user_id, movement_type, quantity_delta,
                         quantity_before, quantity_after, reason)
                    VALUES (?, ?, 'STOCK_IN', 3.000, 9.500, 12.500, 'Legacy migration fixture')
                    """)) {
                statement.setObject(1, productId);
                statement.setObject(2, userId);
                statement.executeUpdate();
            }
        }
    }

    private static Set<String> tableNames(String username, String password, String database, String schema) throws SQLException {
        try (Connection connection = DriverManager.getConnection(databaseUrl(database), username, password);
             var statement = connection.prepareStatement(
                     "SELECT table_name FROM information_schema.tables WHERE table_schema = ?")) {
            statement.setString(1, schema);
            try (var result = statement.executeQuery()) {
                java.util.HashSet<String> names = new java.util.HashSet<>();
                while (result.next()) {
                    names.add(result.getString(1));
                }
                return names;
            }
        }
    }

    private static UUID insertCategory(Connection connection, String name) throws SQLException {
        UUID id = UUID.randomUUID();
        try (var statement = connection.prepareStatement(
                "INSERT INTO categories (id, name) VALUES (?, ?)")) {
            statement.setObject(1, id);
            statement.setString(2, name);
            statement.executeUpdate();
        }
        return id;
    }

    private static UUID insertBranch(Connection connection, String code, String name) throws SQLException {
        UUID id = UUID.randomUUID();
        try (var statement = connection.prepareStatement(
                "INSERT INTO branches (id, code, name) VALUES (?, ?, ?)")) {
            statement.setObject(1, id);
            statement.setString(2, code);
            statement.setString(3, name);
            statement.executeUpdate();
        }
        return id;
    }

    private static void insertProduct(
            Connection connection, UUID categoryId, UUID branchId, String sku, String quantity) throws SQLException {
        boolean originalAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            UUID productId = UUID.randomUUID();
            try (var statement = connection.prepareStatement("""
                    INSERT INTO products (id, category_id, sku, name, unit_price)
                    VALUES (?, ?, ?, 'Integration test product', 12.50)
                    """)) {
                statement.setObject(1, productId);
                statement.setObject(2, categoryId);
                statement.setString(3, sku);
                statement.executeUpdate();
            }
            try (var statement = connection.prepareStatement("""
                    INSERT INTO branch_inventory (branch_id, product_id, quantity_on_hand, minimum_quantity)
                    VALUES (?, ?, ?, 1.000)
                    """)) {
                statement.setObject(1, branchId);
                statement.setObject(2, productId);
                statement.setBigDecimal(3, new java.math.BigDecimal(quantity));
                statement.executeUpdate();
            }
            connection.commit();
        } catch (SQLException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(originalAutoCommit);
        }
    }

    private static void insertUser(Connection connection, String email) throws SQLException {
        try (var statement = connection.prepareStatement(
                "INSERT INTO users (email, password_hash, display_name) VALUES (?, '{bcrypt}test-hash', 'Test User')")) {
            statement.setString(1, email);
            statement.executeUpdate();
        }
    }

    private static void insertNotification(Connection connection, String eventId, UUID recipient) throws SQLException {
        try (var statement = connection.prepareStatement(
                "INSERT INTO notifications "
                        + "(recipient_user_id, event_id, notification_type, title, message) "
                        + "VALUES (?, ?, 'LOW_STOCK', 'Low stock', 'Stock is below minimum')")) {
            statement.setObject(1, recipient);
            statement.setString(2, eventId);
            statement.executeUpdate();
        }
    }

    private static void insertProcessedEvent(Connection connection, String eventId, UUID recipient) throws SQLException {
        try (var statement = connection.prepareStatement(
                "INSERT INTO processed_events (event_id, recipient_user_id) VALUES (?, ?)")) {
            statement.setString(1, eventId);
            statement.setObject(2, recipient);
            statement.executeUpdate();
        }
    }

    private static boolean notificationFlag(Connection connection, String eventId, UUID recipient, String column)
            throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT " + column + " FROM notifications WHERE event_id = ? AND recipient_user_id = ?")) {
            statement.setString(1, eventId);
            statement.setObject(2, recipient);
            try (var result = statement.executeQuery()) {
                assertTrue(result.next());
                return result.getBoolean(1);
            }
        }
    }
}
