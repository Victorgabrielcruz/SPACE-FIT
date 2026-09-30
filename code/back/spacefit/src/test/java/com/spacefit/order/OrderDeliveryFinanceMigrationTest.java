package com.spacefit.order;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class OrderDeliveryFinanceMigrationTest {
	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_order_delivery_finance_migration_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Test
	void retainsHistoricalDeliveryAmountButRejectsItOnNewOrders() {
		var source = new DriverManagerDataSource(POSTGRES.getJdbcUrl(),
				POSTGRES.getUsername(), POSTGRES.getPassword());
		Flyway.configure().dataSource(source).locations("classpath:db/migration/order")
				.target(MigrationVersion.fromVersion("202609281900")).load().migrate();
		var jdbc = new JdbcTemplate(source);
		UUID historical = insert(jdbc, new BigDecimal("7.50"), new BigDecimal("31.50"));

		Flyway.configure().dataSource(source).locations("classpath:db/migration/order")
				.target(MigrationVersion.fromVersion("202609282000")).load().migrate();

		assertEquals(1, jdbc.queryForObject("""
				select count(*) from orders.checkout_order
				where id = ? and subtotal = 24.00 and delivery_fee = 7.50
				  and total = 31.50 and legacy_delivery_fee
				""", Integer.class, historical));
		UUID current = insert(jdbc, new BigDecimal("0.00"), new BigDecimal("24.00"));
		assertEquals(1, jdbc.queryForObject("""
				select count(*) from orders.checkout_order
				where id = ? and delivery_fee = 0 and total = subtotal
				  and not legacy_delivery_fee
				""", Integer.class, current));
		assertThrows(DataIntegrityViolationException.class,
				() -> insert(jdbc, new BigDecimal("7.50"), new BigDecimal("31.50")));
		// Apply the later acceptance migration only after seeding historical DELIVERY data.
		Flyway.configure().dataSource(source).locations("classpath:db/migration/order").load().migrate();
		assertEquals(2, jdbc.queryForObject("select count(*) from orders.checkout_order where delivery_acceptance is null",
				Integer.class));
		assertEquals(new BigDecimal("31.50"), jdbc.queryForObject("select total from orders.checkout_order where id=?",
				BigDecimal.class, historical));
		assertThrows(DataIntegrityViolationException.class,
				() -> insert(jdbc, new BigDecimal("0.00"), new BigDecimal("24.00")));
	}

	private static UUID insert(JdbcTemplate jdbc, BigDecimal fee, BigDecimal total) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into orders.checkout_order
				(id, request_id, request_fingerprint, order_number, customer_id, cart_id,
				 cart_version, payment_id, reservation_id, fulfillment_type, address_snapshot,
				 status, subtotal, delivery_fee, total, created_at)
				values (?, ?, ?, ?, ?, ?, 0, ?, ?, 'DELIVERY', cast(? as jsonb),
				        'PENDING_PAYMENT', 24.00, ?, ?, now())
				""", id, UUID.randomUUID(), "0".repeat(64),
				"SF-%08d".formatted(jdbc.queryForObject(
						"select nextval('orders.order_number_seq')", Long.class)),
				UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
				"{\"addressId\":\"" + UUID.randomUUID() + "\"}", fee, total);
		return id;
	}
}
