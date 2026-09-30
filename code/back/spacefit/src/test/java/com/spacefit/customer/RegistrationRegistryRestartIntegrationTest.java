package com.spacefit.customer;

import com.spacefit.customer.application.CustomerRegistrationService;
import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.domain.user.PasswordHash;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/** Proves a failed internal obligation survives a Spring context restart on the same PostgreSQL. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false", "spacefit.messaging.dispatch-interval=1h"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RegistrationRegistryRestartIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_registration_restart_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	private static UUID userId;

	@Autowired RegisterCustomerAccount registration;
	@Autowired JdbcTemplate jdbc;
	@MockitoBean PasswordHashingPort hashing;
	@MockitoSpyBean CustomerRegistrationService customers;

	@BeforeEach
	void setup() {
		when(hashing.encode(any(char[].class))).thenReturn(new PasswordHash("{bcrypt}encoded"));
	}

	@Test
	@Order(1)
	@DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
	void failedListenerLeavesDurableRegistryObligation() {
		doThrow(new IllegalStateException("injected retryable failure"))
				.when(customers).register(any());
		userId = registration.register(new RegisterCustomerCommand("restart-registration@example.com",
				new PasswordInput("correct horse battery staple".toCharArray()),
				"Maria da Silva", "11999999999", UUID.randomUUID())).userId();
		await(() -> publications("FAILED") == 1);
		assertEquals("PENDING", status());
		assertEquals(0, customerCount());
		assertEquals(0, outboxCount());
	}

	@Test
	@Order(2)
	void restartReplaysObligationAndCompletesOnce() {
		assertTrue(userId != null);
		await(() -> "ACTIVE".equals(status()));
		await(() -> publications("COMPLETED") >= 2);
		assertEquals(1, customerCount());
		assertEquals(0, outboxCount());
	}

	private int publications(String state) {
		return jdbc.queryForObject("select count(*) from event_publication where serialized_event like ? "
				+ "and status = ? and event_type in "
				+ "('com.spacefit.messaging.CustomerRegistrationRequestedEvent', "
				+ "'com.spacefit.messaging.CustomerRegisteredEvent')",
				Integer.class, "%" + userId + "%", state);
	}

	private String status() {
		return jdbc.queryForObject("select customer_registration_status from identity.app_user where id = ?",
				String.class, userId);
	}

	private int customerCount() {
		return jdbc.queryForObject("select count(*) from customer.customer where user_id = ?",
				Integer.class, userId);
	}

	private int outboxCount() {
		return jdbc.queryForObject("select count(*) from messaging.outbound_message where aggregate_id = ?",
				Integer.class, userId);
	}

	private void await(BooleanSupplier condition) {
		long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
		while (System.nanoTime() < deadline) {
			if (condition.getAsBoolean()) return;
			try {
				Thread.sleep(50);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				throw new AssertionError(interrupted);
			}
		}
		throw new AssertionError("Registry obligation did not reach the expected state");
	}
}
