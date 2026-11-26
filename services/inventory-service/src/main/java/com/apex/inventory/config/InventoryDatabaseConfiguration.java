package com.apex.inventory.config;

import com.apex.inventory.database.DatabaseTarget;
import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.SQLException;

@Configuration(proxyBeanMethods = false)
public class InventoryDatabaseConfiguration {
    @Bean
    FlywayMigrationStrategy inventoryDatabaseOwnershipGuard() {
        return (Flyway flyway) -> {
            InventoryDatabaseSettings.fromEnvironment(System.getenv());
            try (var connection = flyway.getConfiguration().getDataSource().getConnection()) {
                DatabaseTarget.requireActualDatabaseName(connection.getCatalog(), "inventory_db");
            } catch (SQLException exception) {
                throw new IllegalStateException("Could not verify inventory database ownership before migration", exception);
            }
            flyway.migrate();
        };
    }
}