package com.spacefit.order;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class OrderLifecycleMigrationTest {
	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_order_lifecycle_migration_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Test
	void migratesPopulatedLegacyOrdersWithoutRewritingTheirHistory() {
		var source = new DriverManagerDataSource(POSTGRES.getJdbcUrl(),
				POSTGRES.getUsername(), POSTGRES.getPassword());
		Flyway.configure().dataSource(source).locations("classpath:db/migration/order")
				.target(MigrationVersion.fromVersion("202609131310")).load().migrate();
		var jdbc = new JdbcTemplate(source);
		UUID pending = insert(jdbc, "PENDING_PAYMENT", "PENDING");
		UUID paid = insert(jdbc, "PAID", "APPROVED");
		UUID cancelled = insert(jdbc, "CANCELLED", "REJECTED");

		Flyway.configure().dataSource(source).locations("classpath:db/migration/order")
				.load().migrate();

		assertEquals(0, jdbc.queryForObject("select count(*) from orders.cancellation_decision", Integer.class));
		assertEquals(0, legacy(jdbc, pending));
		assertEquals(1, legacy(jdbc, paid));
		assertEquals(1, legacy(jdbc, cancelled));
		assertEquals(2, jdbc.queryForObject("""
				select count(*) from orders.checkout_order
				where id in (?, ?) and in_preparation_at is null
				  and in_preparation_actor_id is null and shipped_at is null
				  and delivered_at is null and cancelled_at is null
				""", Integer.class, paid, cancelled));
		assertEquals("PAID", jdbc.queryForObject(
				"select status from orders.checkout_order where id = ?", String.class, paid));
	}

	private static int legacy(JdbcTemplate jdbc, UUID orderId) {
		return jdbc.queryForObject("""
				select count(*) from orders.checkout_order
				where id = ? and legacy_lifecycle
				""", Integer.class, orderId);
	}

	private static UUID insert(JdbcTemplate jdbc, String status, String paymentStatus) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into orders.checkout_order
				(id, request_id, request_fingerprint, order_number, customer_id, cart_id,
				 cart_version, payment_id, reservation_id, fulfillment_type, status,
				 subtotal, delivery_fee, total, created_at, payment_status, payment_resolved_at)
				values (?, ?, ?, ?, ?, ?, 0, ?, ?, 'PICKUP', ?,
				        10.00, 0.00, 10.00, now(), ?, ?)
		""", id, UUID.randomUUID(), "0".repeat(64),
				"SF-%08d".formatted(jdbc.queryForObject(
						"select nextval('orders.order_number_seq')", Long.class)), UUID.randomUUID(),
				UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), status, paymentStatus,
				"PENDING".equals(paymentStatus) ? null : java.sql.Timestamp.from(java.time.Instant.now()));
		return id;
	}
}
