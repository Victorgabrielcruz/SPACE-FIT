package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.domain.user.CustomerRegistrationStatus;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.events.FailedEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/** Customer commit and Identity outcome are separate durable obligations. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false", "spacefit.messaging.dispatch-interval=1h"})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RegistrationOutcomeRecoveryIntegrationTest {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_registration_outcome_recovery_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Autowired RegisterCustomerAccount registration;
	@Autowired JdbcTemplate jdbc;
	@Autowired FailedEventPublications failedPublications;
	@MockitoBean PasswordHashingPort hashing;
	@MockitoSpyBean UserRepositoryAdapter users;

	@Test
	void completedCustomerIsNotDuplicatedWhenIdentityOutcomeInitiallyFails() {
		when(hashing.encode(any(char[].class))).thenReturn(new PasswordHash("{bcrypt}encoded"));
		AtomicBoolean failOutcome = new AtomicBoolean(true);
		doAnswer(invocation -> {
			User user = invocation.getArgument(0);
			if (failOutcome.get() && user.customerRegistrationStatus() == CustomerRegistrationStatus.ACTIVE) {
				throw new IllegalStateException("injected outcome failure");
			}
			return invocation.callRealMethod();
		}).when(users).save(any(User.class));

		UUID userId = registration.register(new RegisterCustomerCommand("outcome-recovery@example.com",
				new PasswordInput("correct horse battery staple".toCharArray()),
				"Maria da Silva", "11999999999", UUID.randomUUID())).userId();
		await(() -> customerCount(userId) == 1 && outcomePublications(userId, "FAILED") == 1);
		assertEquals("PENDING", status(userId));
		assertEquals(0, outboxCount(userId));

		failOutcome.set(false);
		failedPublications.resubmit(ResubmissionOptions.defaults());
		await(() -> "ACTIVE".equals(status(userId)) && outcomePublications(userId, "COMPLETED") == 1);
		assertEquals(1, customerCount(userId));
	}

	private int outcomePublications(UUID userId, String state) {
		return jdbc.queryForObject("select count(*) from event_publication where "
				+ "event_type = 'com.spacefit.messaging.CustomerRegisteredEvent' "
				+ "and serialized_event like ? and status = ?", Integer.class, "%" + userId + "%", state);
	}

	private int customerCount(UUID userId) {
		return jdbc.queryForObject("select count(*) from customer.customer where user_id = ?", Integer.class, userId);
	}

	private String status(UUID userId) {
		return jdbc.queryForObject("select customer_registration_status from identity.app_user where id = ?",
				String.class, userId);
	}

	private int outboxCount(UUID userId) {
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
		throw new AssertionError("Outcome publication did not reach the expected state");
	}
}
