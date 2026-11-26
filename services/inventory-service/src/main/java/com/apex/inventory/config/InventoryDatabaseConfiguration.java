package com.apex.inventory.config;

import com.apex.inventory.database.DatabaseTarget;
import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.SQLException;
import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
public class InventoryDatabaseConfiguration {
    @Bean
    FlywayMigrationStrategy inventoryDatabaseOwnershipGuard(
            DataSource dataSource,
            @Value("${spring.datasource.url}") String jdbcUrl) {
        return (Flyway flyway) -> {
            DatabaseTarget.forInventory(jdbcUrl);
            try (var connection = dataSource.getConnection()) {
                DatabaseTarget.requireActualDatabaseName(connection.getCatalog(), "inventory_db");
            } catch (SQLException exception) {
                throw new IllegalStateException("Could not verify inventory database ownership before migration", exception);
            }
            flyway.migrate();
        };
    }
}
