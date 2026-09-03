package com.spacefit.customer;

import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.domain.user.PasswordHash;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "spring.docker.compose.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CustomerIdentityTransactionalIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_customer_identity_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@MockitoBean PasswordHashingPort passwordHashing;
	@MockitoBean SessionPort sessions;

	@Autowired RegisterCustomerAccount registration;
	@Autowired JdbcTemplate jdbc;

	@BeforeEach
	void hashPasswords() {
		when(passwordHashing.encode(any(char[].class))).thenReturn(new PasswordHash("{bcrypt}encoded"));
	}

	@Test
	void completesIdentityAndCustomerThroughReliableLocalMessaging() {
		registration.register(command("integrated@example.com", "11999999999"));

		UUID userId = jdbc.queryForObject(
				"select id from identity.app_user where email = 'integrated@example.com'", UUID.class);
		await("customer registration to become active", () -> "ACTIVE".equals(jdbc.queryForObject(
				"select customer_registration_status from identity.app_user where id = ?", String.class, userId)));
		assertEquals(1, count("select count(*) from customer.customer where user_id = ?", userId));
		assertEquals(1, count("select count(*) from messaging.processed_message processed "
				+ "join messaging.outbound_message outbound on outbound.event_id = processed.event_id "
				+ "where processed.consumer_name = 'identity-customer-registration-outcome-v1' "
				+ "and outbound.payload ->> 'userId' = ?", userId.toString()));
	}

	@Test
	void recordsFailedRegistrationWhenCustomerRejectsTheMessage() {
		int usersBefore = count("select count(*) from identity.app_user");
		int customersBefore = count("select count(*) from customer.customer");

		registration.register(command("joint-rollback@example.com", "--------"));
		await("invalid customer registration to fail", () -> "FAILED".equals(jdbc.queryForObject(
				"select customer_registration_status from identity.app_user where email = ?",
				String.class, "joint-rollback@example.com")));

		assertEquals(usersBefore + 1, count("select count(*) from identity.app_user"));
		assertEquals(customersBefore, count("select count(*) from customer.customer"));
		assertEquals(1, count("select count(*) from identity.app_user where email = ? and active = false",
				"joint-rollback@example.com"));
		UUID failedUserId = jdbc.queryForObject(
				"select id from identity.app_user where email = 'joint-rollback@example.com'", UUID.class);
		assertEquals(0, count("select count(*) from customer.customer c join identity.app_user u on u.id = c.user_id "
				+ "where u.email = ?", "joint-rollback@example.com"));
		assertEquals(1, count("select count(*) from messaging.processed_message processed "
				+ "join messaging.outbound_message outbound on outbound.event_id = processed.event_id "
				+ "where processed.consumer_name = 'customer-registration-request-v1' "
				+ "and outbound.aggregate_id = ?", failedUserId));
	}

	private RegisterCustomerCommand command(String email, String phone) {
		return new RegisterCustomerCommand(email,
				new PasswordInput("correct horse battery staple".toCharArray()),
				"Maria da Silva", phone, UUID.randomUUID());
	}

	private int count(String sql, Object... arguments) {
		return jdbc.queryForObject(sql, Integer.class, arguments);
	}

	private void await(String description, java.util.function.BooleanSupplier condition) {
		long deadline = System.nanoTime() + java.time.Duration.ofSeconds(10).toNanos();
		while (System.nanoTime() < deadline) {
			if (condition.getAsBoolean()) {
				return;
			}
			try {
				Thread.sleep(50);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				throw new AssertionError("Interrupted while waiting for " + description, exception);
			}
		}
		throw new AssertionError("Timed out waiting for " + description);
	}
}
