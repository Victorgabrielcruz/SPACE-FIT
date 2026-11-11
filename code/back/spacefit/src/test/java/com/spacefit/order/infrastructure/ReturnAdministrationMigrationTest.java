package com.spacefit.order.infrastructure;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import java.util.UUID;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class ReturnAdministrationMigrationTest {
    @Container static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("return_admin_upgrade").withUsername("spacefit").withPassword("spacefit_test");

    @Test void upgradesPopulatedOrderAndIdentityWithoutCreatingOperationalFactsOrChangingHistoricalData() {
        var source = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        var flyway = Flyway.configure().dataSource(source).locations("classpath:db/migration/identity", "classpath:db/migration/order");
        assertEquals(25, flyway.target(MigrationVersion.fromVersion("202611091200")).load().migrate().migrationsExecuted);
        var jdbc = new JdbcTemplate(source);
        UUID actor = UUID.randomUUID();
        jdbc.update("INSERT INTO identity.app_user(id,email,password_hash,active,created_at,updated_at) VALUES (?,?,'synthetic-history',true,now(),now())",
                actor, actor + "@example.test");
        jdbc.update("INSERT INTO identity.user_role(user_id,role_id) SELECT ?,id FROM identity.role WHERE code='OWNER'", actor);
        var order = ReturnOrderFixture.insert(jdbc, true, 3);
        UUID process = UUID.randomUUID(); UUID item = UUID.randomUUID();
        jdbc.update("INSERT INTO orders.return_process VALUES (?,?,'COMMERCIAL','REQUESTED',?,now())", process, order.id(), actor);
        jdbc.update("INSERT INTO orders.return_item VALUES (?,?,?,?,3,'REQUESTED')", item, process, order.id(), order.items().getFirst());
        jdbc.update("INSERT INTO orders.return_transition(return_id,kind,actor_id,correlation_id,recorded_at) VALUES (?,'REQUESTED',?,?,now())",
                process, actor, UUID.randomUUID());
        var beforeUser = jdbc.queryForMap("SELECT * FROM identity.app_user WHERE id=?", actor);
        var beforeProcess = jdbc.queryForMap("SELECT * FROM orders.return_process WHERE id=?", process);
        var beforeItem = jdbc.queryForMap("SELECT * FROM orders.return_item WHERE id=?", item);
        var beforeOrder = jdbc.queryForMap("SELECT * FROM orders.checkout_order WHERE id=?", order.id());
        var beforeHistory = jdbc.queryForList("SELECT * FROM orders.return_transition WHERE return_id=?", process);

        assertEquals(2, flyway.target(MigrationVersion.LATEST).load().migrate().migrationsExecuted);

        assertEquals(beforeUser, jdbc.queryForMap("SELECT * FROM identity.app_user WHERE id=?", actor));
        assertEquals(beforeProcess, jdbc.queryForMap("SELECT * FROM orders.return_process WHERE id=?", process));
        assertEquals(beforeItem, jdbc.queryForMap("SELECT * FROM orders.return_item WHERE id=?", item));
        assertEquals(beforeOrder, jdbc.queryForMap("SELECT * FROM orders.checkout_order WHERE id=?", order.id()));
        assertEquals(beforeHistory, jdbc.queryForList("SELECT * FROM orders.return_transition WHERE return_id=?", process));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM orders.return_admin_operation", Integer.class));
        assertEquals(7, jdbc.queryForObject("""
                SELECT COUNT(*) FROM identity.role_permission rp JOIN identity.role r ON r.id=rp.role_id
                JOIN identity.permission p ON p.id=rp.permission_id WHERE r.code='OWNER' AND p.code LIKE 'RETURN_%'
                """, Integer.class));
        assertEquals(0, jdbc.queryForObject("""
                SELECT COUNT(*) FROM identity.role_permission rp JOIN identity.role r ON r.id=rp.role_id
                JOIN identity.permission p ON p.id=rp.permission_id WHERE r.code IN ('EMPLOYEE','MANAGER','CUSTOMER') AND p.code LIKE 'RETURN_%'
                """, Integer.class));
    }
}
