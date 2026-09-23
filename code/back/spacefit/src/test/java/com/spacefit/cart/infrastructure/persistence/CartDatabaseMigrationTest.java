package com.spacefit.cart.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = {
		"spring.flyway.locations=classpath:db/migration/identity,classpath:db/migration/customer,classpath:db/migration/catalog,classpath:db/migration/cart,classpath:db/migration/messaging,classpath:db/migration/storefront-content,classpath:db/migration/payment",
		"spring.flyway.clean-disabled=true",
		"spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CartDatabaseMigrationTest {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_cart_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	SpringDataCartRepository carts;

	@Test
	void appliesCartMigrationsAndValidatesJpaMappings() {
		Integer migrations = jdbc.queryForObject("""
				select count(*) from public.flyway_schema_history
				where success = true and description like 'cart %'
				""", Integer.class);
		List<String> tables = jdbc.queryForList("""
				select table_name from information_schema.tables
				where table_schema = 'cart'
				""", String.class);

		assertEquals(2, migrations);
		assertEquals(Set.of("cart", "cart_item"), Set.copyOf(tables));
	}

	@Test
	void allowsOnlyOneActiveCartPerCustomer() {
		UUID customerId = UUID.randomUUID();
		insertCart(UUID.randomUUID(), customerId, "ACTIVE", null);

		assertThrows(DataAccessException.class,
				() -> insertCart(UUID.randomUUID(), customerId, "ACTIVE", null));
		insertCart(UUID.randomUUID(), customerId, "CONVERTED", UUID.randomUUID());
	}

	@Test
	void enforcesCartStatusConversionVersionAndTimestampRules() {
		assertThrows(DataAccessException.class,
				() -> insertCart(UUID.randomUUID(), UUID.randomUUID(), "UNKNOWN", null));
		assertThrows(DataAccessException.class,
				() -> insertCart(UUID.randomUUID(), UUID.randomUUID(), "CONVERTED", null));
		assertThrows(DataAccessException.class, () -> jdbc.update("""
				insert into cart.cart
				(id, customer_id, status, created_at, updated_at, version)
				values (?, ?, 'ACTIVE', current_timestamp, current_timestamp - interval '1 minute', -1)
				""", UUID.randomUUID(), UUID.randomUUID()));
	}

	@Test
	void enforcesItemOwnershipQuantityAndVariantUniqueness() {
		UUID cartId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		insertCart(cartId, UUID.randomUUID(), "ACTIVE", null);
		insertItem(UUID.randomUUID(), cartId, variantId, 1);

		assertThrows(DataAccessException.class,
				() -> insertItem(UUID.randomUUID(), cartId, variantId, 2));
		assertThrows(DataAccessException.class,
				() -> insertItem(UUID.randomUUID(), cartId, UUID.randomUUID(), 0));
		assertThrows(DataAccessException.class,
				() -> insertItem(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), 1));
	}

	@Test
	void cascadesOwnedItemsWhenCartIsDeleted() {
		UUID cartId = UUID.randomUUID();
		UUID itemId = UUID.randomUUID();
		insertCart(cartId, UUID.randomUUID(), "ACTIVE", null);
		insertItem(itemId, cartId, UUID.randomUUID(), 1);

		jdbc.update("delete from cart.cart where id = ?", cartId);

		assertEquals(0, jdbc.queryForObject(
				"select count(*) from cart.cart_item where id = ?", Integer.class, itemId));
	}

	@Test
	@Transactional
	void itemLookupCannotCrossCustomerOwnershipBoundary() {
		UUID customerA = UUID.randomUUID();
		UUID customerB = UUID.randomUUID();
		UUID cartA = UUID.randomUUID();
		UUID cartB = UUID.randomUUID();
		UUID itemB = UUID.randomUUID();
		insertCart(cartA, customerA, "ACTIVE", null);
		insertCart(cartB, customerB, "ACTIVE", null);
		insertItem(itemB, cartB, UUID.randomUUID(), 1);

		assertTrue(carts.findByCustomerIdAndStatusAndItemIdForUpdate(
				customerA, com.spacefit.cart.domain.cart.CartStatus.ACTIVE, itemB).isEmpty());
		assertEquals(cartB, carts.findByCustomerIdAndStatusAndItemIdForUpdate(
				customerB, com.spacefit.cart.domain.cart.CartStatus.ACTIVE, itemB).orElseThrow().id());
	}

	@Test
	void createsNamedConstraintsOperationalIndexesAndNoCrossModuleForeignKeys() {
		List<String> constraints = jdbc.queryForList("""
				select constraint_name from information_schema.table_constraints
				where constraint_schema = 'cart'
				""", String.class);
		List<String> indexes = jdbc.queryForList("""
				select indexname from pg_indexes where schemaname = 'cart'
				""", String.class);
		Integer crossModuleForeignKeys = jdbc.queryForObject("""
				select count(*)
				from information_schema.referential_constraints rc
				join information_schema.table_constraints tc
				  on tc.constraint_schema = rc.constraint_schema
				 and tc.constraint_name = rc.constraint_name
				join information_schema.constraint_column_usage ccu
				  on ccu.constraint_schema = rc.unique_constraint_schema
				 and ccu.constraint_name = rc.unique_constraint_name
				where tc.table_schema = 'cart' and ccu.table_schema <> 'cart'
				""", Integer.class);

		assertTrue(constraints.containsAll(Set.of("fk_cart_item_cart", "uk_cart_item_variant",
				"ck_cart_status", "ck_cart_conversion_state", "ck_cart_item_quantity")));
		assertTrue(indexes.containsAll(Set.of("uk_cart_active_customer", "ix_cart_customer_status",
				"ix_cart_converted_order", "ix_cart_item_variant")));
		assertEquals(0, crossModuleForeignKeys);
	}

	private void insertCart(UUID id, UUID customerId, String status, UUID convertedOrderId) {
		jdbc.update("""
				insert into cart.cart
				(id, customer_id, status, converted_order_id, created_at, updated_at, version)
				values (?, ?, ?, ?, current_timestamp, current_timestamp, 0)
				""", id, customerId, status, convertedOrderId);
	}

	private void insertItem(UUID id, UUID cartId, UUID variantId, int quantity) {
		jdbc.update("""
				insert into cart.cart_item
				(id, cart_id, product_variant_id, quantity, created_at, updated_at)
				values (?, ?, ?, ?, current_timestamp, current_timestamp)
				""", id, cartId, variantId, quantity);
	}
}
