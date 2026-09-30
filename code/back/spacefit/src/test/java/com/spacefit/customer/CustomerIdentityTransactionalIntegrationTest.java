package com.spacefit.customer;

import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.User;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.messaging.CustomerRegistrationRequestedEvent;
import com.spacefit.messaging.CustomerRegistrationRequestedPayload;
import com.spacefit.messaging.CustomerRegistrationFailedPayload;
import com.spacefit.messaging.CustomerRegisteredPayload;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.RegistrationMessageTypes;
import com.spacefit.messaging.infrastructure.consumer.InboundMessageProcessor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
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
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
	@Autowired ObjectMapper mapper;
	@Autowired InboundMessageProcessor legacy;
	@Autowired ApplicationEventPublisher events;
	@Autowired TransactionTemplate transactions;
	@Autowired UserRepository users;
	@Autowired RoleRepository roles;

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
		assertEquals(0, registrationOutboxCount(userId));
		await("registry request and outcome completion", () -> publicationCount(userId, "COMPLETED") >= 2);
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
		assertEquals(0, registrationOutboxCount(failedUserId));
		await("registry failure outcome completion", () -> publicationCount(failedUserId, "COMPLETED") >= 2);
	}

	@Test
	void lateLegacyRequestAndOutcomeDoNotDuplicateCustomerOrReverseIdentity() {
		registration.register(command("late-legacy@example.com", "11999999999"));
		UUID userId = userId("late-legacy@example.com");
		awaitStatus(userId, "ACTIVE");
		jdbc.update("update customer.customer set full_name = 'Maria Atualizada' where user_id = ?", userId);

		UUID legacyEventId = UUID.randomUUID();
		jdbc.update("""
				insert into messaging.outbound_message
				(event_id,event_type,event_version,occurred_at,correlation_id,aggregate_id,
				 payload,status,attempts,next_attempt_at)
				values (?,?,1,now(),?,?,cast(? as jsonb),'PENDING',0,now())
				""", legacyEventId, RegistrationMessageTypes.CUSTOMER_REGISTRATION_REQUESTED,
				UUID.randomUUID(), userId, mapper.writeValueAsString(
					new CustomerRegistrationRequestedPayload(userId, "Maria da Silva", "11999999999")));
		await("historical outbox drained", () -> count(
				"select count(*) from messaging.outbound_message where event_id = ? and status = 'PUBLISHED'",
				legacyEventId) == 1);
		await("legacy outcome processed", () -> count("""
				select count(*) from messaging.processed_message p
				join messaging.outbound_message o on o.event_id = p.event_id
				where o.aggregate_id = ? and o.event_type = 'customer.registered'
				""", userId) >= 1);
		assertEquals(1, count("select count(*) from customer.customer where user_id = ?", userId));
		assertEquals("ACTIVE", status(userId));

		EventEnvelope staleFailure = new EventEnvelope(UUID.randomUUID(),
				RegistrationMessageTypes.CUSTOMER_REGISTRATION_FAILED, 1, Instant.now(),
				UUID.randomUUID(), userId, mapper.valueToTree(
					new CustomerRegistrationFailedPayload(userId, "CUSTOMER_DATA_INVALID")));
		legacy.process(staleFailure);
		legacy.process(staleFailure);
		assertEquals("ACTIVE", status(userId));
		assertEquals(1, count("select count(*) from messaging.processed_message where event_id = ?",
				staleFailure.eventId()));
	}

	@Test
	void registryRedeliveryWithDifferentEventIdKeepsOneBusinessEffect() {
		registration.register(command("registry-replay@example.com", "11999999999"));
		UUID userId = userId("registry-replay@example.com");
		awaitStatus(userId, "ACTIVE");
		jdbc.update("update customer.customer set full_name = 'Maria Atualizada' where user_id = ?", userId);
		transactions.executeWithoutResult(ignored -> events.publishEvent(
				new CustomerRegistrationRequestedEvent(UUID.randomUUID(), UUID.randomUUID(),
						userId, "Maria da Silva", "11999999999", Instant.now())));
		await("duplicate registry publication completed", () -> publicationCount(userId, "COMPLETED") >= 4);
		assertEquals(1, count("select count(*) from customer.customer where user_id = ?", userId));
		assertEquals(0, registrationOutboxCount(userId));
		assertEquals("ACTIVE", status(userId));
	}

	@Test
	void concurrentCrossPathDeliveryCreatesAtMostOneCustomer() throws Exception {
		UUID userId = UUID.randomUUID();
		transactions.executeWithoutResult(ignored -> users.save(User.registerCustomerPending(userId,
				NormalizedEmail.of("concurrent-cross-path@example.com"), new PasswordHash("{bcrypt}encoded"),
				roles.findByCode(RoleCode.CUSTOMER).orElseThrow(), Instant.now())));
		assertEquals(0, count("select count(*) from customer.customer where user_id = ?", userId));
		CountDownLatch start = new CountDownLatch(1);
		var pool = Executors.newFixedThreadPool(3);
		try {
			var first = pool.submit(() -> { start.await(); legacy.process(legacyRequest(userId)); return null; });
			var second = pool.submit(() -> { start.await(); legacy.process(legacyRequest(userId)); return null; });
			var registry = pool.submit(() -> {
				start.await();
				transactions.executeWithoutResult(ignored -> events.publishEvent(
						new CustomerRegistrationRequestedEvent(UUID.randomUUID(), UUID.randomUUID(),
								userId, "Maria da Silva", "11999999999", Instant.now())));
				return null;
			});
			start.countDown();
			first.get(10, TimeUnit.SECONDS);
			second.get(10, TimeUnit.SECONDS);
			registry.get(10, TimeUnit.SECONDS);
		} finally {
			pool.shutdownNow();
		}
		awaitStatus(userId, "ACTIVE");
		await("registry concurrent request completed", () -> publicationCount(userId, "COMPLETED") >= 2);
		assertEquals(1, count("select count(*) from customer.customer where user_id = ?", userId));
		assertEquals("ACTIVE", status(userId));
	}

	@Test
	void incompatibleHistoricalSuccessCannotReverseTerminalFailure() {
		registration.register(command("terminal-failure@example.com", "--------"));
		UUID userId = userId("terminal-failure@example.com");
		awaitStatus(userId, "FAILED");
		EventEnvelope duplicateFailure = new EventEnvelope(UUID.randomUUID(),
				RegistrationMessageTypes.CUSTOMER_REGISTRATION_FAILED, 1, Instant.now(), UUID.randomUUID(),
				userId, mapper.valueToTree(new CustomerRegistrationFailedPayload(userId, "CUSTOMER_DATA_INVALID")));
		legacy.process(duplicateFailure);
		legacy.process(duplicateFailure);
		EventEnvelope incompatible = new EventEnvelope(UUID.randomUUID(),
				RegistrationMessageTypes.CUSTOMER_REGISTERED, 1, Instant.now(), UUID.randomUUID(),
				userId, mapper.valueToTree(new CustomerRegisteredPayload(userId, UUID.randomUUID())));
		assertThrows(com.spacefit.identity.domain.DomainValidationException.class,
				() -> legacy.process(incompatible));
		assertEquals("FAILED", status(userId));
		assertEquals(0, count("select count(*) from messaging.processed_message where event_id = ?",
				incompatible.eventId()));
	}

	@Test
	void rolledBackIdentityRegistrationLeavesNoRegistryObligation() {
		String email = "rolled-back-registration@example.com";
		AtomicReference<UUID> userId = new AtomicReference<>();
		assertThrows(IllegalStateException.class, () -> transactions.executeWithoutResult(ignored -> {
			userId.set(registration.register(command(email, "11999999999")).userId());
			throw new IllegalStateException("injected transaction rollback");
		}));
		assertEquals(0, count("select count(*) from identity.app_user where email = ?", email));
		assertEquals(0, count("select count(*) from event_publication "
				+ "where event_type = 'com.spacefit.messaging.CustomerRegistrationRequestedEvent' "
				+ "and serialized_event like ?", "%" + userId.get() + "%"));
	}

	private EventEnvelope legacyRequest(UUID userId) {
		return new EventEnvelope(UUID.randomUUID(), RegistrationMessageTypes.CUSTOMER_REGISTRATION_REQUESTED,
				1, Instant.now(), UUID.randomUUID(), userId,
				mapper.valueToTree(new CustomerRegistrationRequestedPayload(userId,
						"Maria da Silva", "11999999999")));
	}

	private UUID userId(String email) {
		return jdbc.queryForObject("select id from identity.app_user where email = ?", UUID.class, email);
	}

	private String status(UUID userId) {
		return jdbc.queryForObject("select customer_registration_status from identity.app_user where id = ?",
				String.class, userId);
	}

	private void awaitStatus(UUID userId, String expected) {
		await("user status " + expected, () -> expected.equals(status(userId)));
	}

	private int registrationOutboxCount(UUID userId) {
		return count("select count(*) from messaging.outbound_message where aggregate_id = ? "
				+ "and event_type in ('identity.customer-registration-requested', "
				+ "'customer.registered', 'customer.registration-failed')", userId);
	}

	private int publicationCount(UUID userId, String status) {
		return count("select count(*) from event_publication where serialized_event like ? "
				+ "and event_type in ('com.spacefit.messaging.CustomerRegistrationRequestedEvent', "
				+ "'com.spacefit.messaging.CustomerRegisteredEvent', "
				+ "'com.spacefit.messaging.CustomerRegistrationFailedEvent') and status = ?",
				"%" + userId + "%", status);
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
