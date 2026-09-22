package com.spacefit.customer.infrastructure.persistence;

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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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
class CustomerDatabaseMigrationTest {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_customer_test")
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

	@Test
	void appliesCustomerMigrationsAndValidatesJpaMappings() {
		Integer migrations = jdbc.queryForObject("""
				select count(*) from public.flyway_schema_history
				where success = true and description like 'customer %'
				""", Integer.class);
		List<String> tables = jdbc.queryForList("""
				select table_name from information_schema.tables
				where table_schema = 'customer'
				""", String.class);

		assertEquals(2, migrations);
		assertEquals(Set.of("customer", "address"), Set.copyOf(tables));
	}

	@Test
	void enforcesOneCustomerPerExternalUser() {
		UUID userId = UUID.randomUUID();
		insertCustomer(UUID.randomUUID(), userId, "Cliente Um", "+5531999999999");

		assertThrows(DataAccessException.class,
				() -> insertCustomer(UUID.randomUUID(), userId, "Cliente Dois", null));
	}

	@Test
	void enforcesCustomerDomainChecks() {
		assertThrows(DataAccessException.class,
				() -> insertCustomer(UUID.randomUUID(), UUID.randomUUID(), " X ", null));
		assertThrows(DataAccessException.class,
				() -> insertCustomer(UUID.randomUUID(), UUID.randomUUID(), "Cliente", "telefone"));
		assertThrows(DataAccessException.class, () -> jdbc.update("""
				insert into customer.customer
				(id, user_id, full_name, active, created_at, updated_at, version)
				values (?, ?, 'Cliente', true, current_timestamp, current_timestamp - interval '1 minute', 0)
				""", UUID.randomUUID(), UUID.randomUUID()));
	}

	@Test
	void enforcesAddressOwnershipAndBrazilianFields() {
		UUID customerId = UUID.randomUUID();
		insertCustomer(customerId, UUID.randomUUID(), "Cliente Endereco", null);

		assertThrows(DataAccessException.class,
				() -> insertAddress(UUID.randomUUID(), UUID.randomUUID(), false, "30140071", "MG", "BR"));
		assertThrows(DataAccessException.class,
				() -> insertAddress(UUID.randomUUID(), customerId, false, "30140", "MG", "BR"));
		assertThrows(DataAccessException.class,
				() -> insertAddress(UUID.randomUUID(), customerId, false, "30140071", "XX", "BR"));
		assertThrows(DataAccessException.class,
				() -> insertAddress(UUID.randomUUID(), customerId, false, "30140071", "MG", "US"));
	}

	@Test
	void allowsSeveralSecondaryAddressesButOnlyOnePrimary() {
		UUID customerId = UUID.randomUUID();
		insertCustomer(customerId, UUID.randomUUID(), "Cliente Principal", null);
		insertAddress(UUID.randomUUID(), customerId, false, "30140071", "MG", "BR");
		insertAddress(UUID.randomUUID(), customerId, false, "01310100", "SP", "BR");
		insertAddress(UUID.randomUUID(), customerId, true, "20040002", "RJ", "BR");

		assertThrows(DataAccessException.class,
				() -> insertAddress(UUID.randomUUID(), customerId, true, "70040900", "DF", "BR"));
	}

	@Test
	void concurrentPrimaryInsertsCanNeverCreateTwoPrimaryAddresses() throws Exception {
		UUID customerId = UUID.randomUUID();
		insertCustomer(customerId, UUID.randomUUID(), "Cliente Concorrente", null);
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<Throwable> first = executor.submit(() -> insertPrimaryAfter(start, customerId, "30140071", "MG"));
			Future<Throwable> second = executor.submit(() -> insertPrimaryAfter(start, customerId, "01310100", "SP"));
			start.countDown();

			List<Throwable> failures = java.util.Arrays.asList(result(first), result(second)).stream()
					.filter(java.util.Objects::nonNull).toList();
			assertEquals(1, failures.size());
			assertInstanceOf(DataAccessException.class, failures.getFirst());
			assertEquals(1, jdbc.queryForObject("""
					select count(*) from customer.address
					where customer_id = ? and is_primary = true
					""", Integer.class, customerId));
		} finally {
			executor.shutdownNow();
		}
	}

	@Test
	void cascadesOwnedAddressesWhenCustomerIsDeleted() {
		UUID customerId = UUID.randomUUID();
		UUID addressId = UUID.randomUUID();
		insertCustomer(customerId, UUID.randomUUID(), "Cliente Exclusao", null);
		insertAddress(addressId, customerId, true, "30140071", "MG", "BR");

		jdbc.update("delete from customer.customer where id = ?", customerId);

		assertEquals(0, jdbc.queryForObject(
				"select count(*) from customer.address where id = ?", Integer.class, addressId));
	}

	@Test
	void createsPrimaryAndAdministrativeSearchIndexes() {
		List<String> indexes = jdbc.queryForList("""
				select indexname from pg_indexes
				where schemaname = 'customer'
				""", String.class);
		String primaryDefinition = jdbc.queryForObject("""
				select indexdef from pg_indexes
				where schemaname = 'customer' and indexname = 'ux_customer_address_one_primary'
				""", String.class);

		assertTrue(indexes.containsAll(Set.of("ix_customer_active_name", "ix_customer_created_at",
				"ix_customer_address_customer_created", "ux_customer_address_one_primary")));
		assertTrue(primaryDefinition.toLowerCase().contains("unique"));
		assertTrue(primaryDefinition.toLowerCase().contains("where (is_primary = true)"));
	}

	private void insertCustomer(UUID id, UUID userId, String fullName, String phone) {
		jdbc.update("""
				insert into customer.customer
				(id, user_id, full_name, phone, active, created_at, updated_at, version)
				values (?, ?, ?, ?, true, current_timestamp, current_timestamp, 0)
				""", id, userId, fullName, phone);
	}

	private void insertAddress(UUID id, UUID customerId, boolean primary,
			String postalCode, String state, String country) {
		jdbc.update("""
				insert into customer.address
				(id, customer_id, label, recipient_name, postal_code, street, number, complement,
				 neighborhood, city, state, country, is_primary, created_at, updated_at)
				values (?, ?, 'Casa', 'Cliente Teste', ?, 'Rua Teste', '10', null,
				        'Centro', 'Belo Horizonte', ?, ?, ?, current_timestamp, current_timestamp)
				""", id, customerId, postalCode, state, country, primary);
	}

	private Throwable insertPrimaryAfter(CountDownLatch start, UUID customerId,
			String postalCode, String state) {
		try {
			start.await();
			insertAddress(UUID.randomUUID(), customerId, true, postalCode, state, "BR");
			return null;
		} catch (Throwable failure) {
			return failure;
		}
	}

	private static Throwable result(Future<Throwable> attempt)
			throws InterruptedException, ExecutionException {
		return attempt.get();
	}
}
