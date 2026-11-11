package com.spacefit.order.infrastructure;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
class ReturnFoundationMigrationTest {
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("return_upgrade").withUsername("spacefit").withPassword("spacefit_test");

    @Test
    void upgradesOrderAndLineSnapshotsWithoutBackfillingReturns() {
        var source = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        var migrations = Flyway.configure().dataSource(source).locations("classpath:db/migration/order");
        assertEquals(7, migrations.target(MigrationVersion.fromVersion("202611051200")).load().migrate().migrationsExecuted);
        var jdbc = new JdbcTemplate(source);
        var order = ReturnOrderFixture.insert(jdbc, true, 5);
        var beforeOrder = jdbc.queryForMap("SELECT * FROM orders.checkout_order WHERE id = ?", order.id());
        var beforeItem = jdbc.queryForMap("SELECT * FROM orders.checkout_order_item WHERE order_id = ?", order.id());

        assertEquals(1, migrations.target(MigrationVersion.fromVersion("202611091200")).load().migrate().migrationsExecuted);

        assertEquals(1, migrations.target(MigrationVersion.LATEST).load().migrate().migrationsExecuted);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM orders.return_admin_operation", Integer.class));
        assertEquals(beforeOrder, jdbc.queryForMap("SELECT * FROM orders.checkout_order WHERE id = ?", order.id()));
        assertEquals(beforeItem, jdbc.queryForMap("SELECT * FROM orders.checkout_order_item WHERE order_id = ?", order.id()));
        for (String table : new String[]{"return_process", "return_item", "return_transition"}) {
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM orders." + table, Integer.class));
        }
    }
}
