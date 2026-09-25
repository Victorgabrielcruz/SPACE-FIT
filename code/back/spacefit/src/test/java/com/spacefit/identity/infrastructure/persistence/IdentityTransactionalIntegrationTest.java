package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.AuditApplicationService;
import com.spacefit.identity.application.RegisterCustomerAccount;
import com.spacefit.identity.application.UserManagementService;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.ActorType;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.LastOwnerException;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import com.spacefit.messaging.BusinessMessagePublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = {
		"spring.flyway.locations=classpath:db/migration/identity,classpath:db/migration/customer,classpath:db/migration/catalog,classpath:db/migration/cart,classpath:db/migration/messaging,classpath:db/migration/storefront-content,classpath:db/migration/payment",
		"spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({UserRepositoryAdapter.class, RoleRepositoryAdapter.class, AuditLogRepositoryAdapter.class,
		RegisterCustomerAccount.class, UserManagementService.class, AuditApplicationService.class,
		IdentityTransactionalIntegrationTest.Dependencies.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class IdentityTransactionalIntegrationTest {

	private static final Instant NOW = Instant.parse("2026-09-02T15:00:00Z");

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_identity_transaction_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@Autowired RegisterCustomerAccount registration;
	@Autowired UserManagementService userManagement;
	@Autowired UserRepository users;
	@Autowired RoleRepository roles;
	@Autowired BusinessMessagePublisher messages;
	@Autowired SessionPort sessions;
	@Autowired JdbcTemplate jdbc;

	@AfterEach
	void cleanDatabaseAndMocks() {
		reset(messages, sessions);
		jdbc.update("""
				delete from identity.user_role where user_id in
				(select id from identity.app_user where email in
				('revocation-target@example.com', 'revocation-other@example.com'))
				""");
		jdbc.update("""
				delete from identity.app_user where email in
				('revocation-target@example.com', 'revocation-other@example.com')
				""");
	}

	@Test
	void rollsBackRoleChangeAndAuditWhenSessionRevocationFails() {
		Role ownerRole = roles.findByCode(RoleCode.OWNER).orElseThrow();
		User target = owner("revocation-target@example.com", ownerRole);
		User anotherOwner = owner("revocation-other@example.com", ownerRole);
		users.save(target);
		users.save(anotherOwner);
		doThrow(new IllegalStateException("Session repository unavailable"))
				.when(sessions).invalidateAllForPrincipal(target.email().value());
		Actor actor = new Actor(anotherOwner.id(), ActorType.USER, Set.of(PermissionCode.USER_MANAGE));

		assertThrows(IllegalStateException.class, () -> userManagement.replaceRoles(actor, target.id(),
				Set.of(RoleCode.CUSTOMER), UUID.randomUUID()));

		assertEquals(Set.of(RoleCode.OWNER), users.findById(target.id()).orElseThrow().roles().stream()
				.map(Role::code).collect(java.util.stream.Collectors.toSet()));
		assertEquals(0, jdbc.queryForObject(
				"select count(*) from identity.audit_log where action = 'USER_ROLE_CHANGED' and resource_id = ?",
				Integer.class, target.id().toString()));
	}

	@Test
	void rollsBackUserWhenTransactionalOutboxWriteFails() {
		when(messages.publish(any(), any(Integer.class), any(), any(), any()))
				.thenThrow(new IllegalStateException("Outbox write failed"));

		assertThrows(IllegalStateException.class, () -> registration.register(new RegisterCustomerCommand(
				"rollback@example.com", password(), "Rollback Customer", null, UUID.randomUUID())));

		assertEquals(0, jdbc.queryForObject(
				"select count(*) from identity.app_user where email = 'rollback@example.com'", Integer.class));
	}

	@Test
	void concurrentOwnerDeactivationAlwaysKeepsOneActiveOwner() throws Exception {
		Role ownerRole = roles.findByCode(RoleCode.OWNER).orElseThrow();
		User first = owner("first-owner@example.com", ownerRole);
		User second = owner("second-owner@example.com", ownerRole);
		users.save(first);
		users.save(second);
		Actor actor = new Actor(first.id(), ActorType.USER, Set.of(PermissionCode.USER_MANAGE));
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		List<Future<Throwable>> attempts = new ArrayList<>();
		try {
			attempts.add(executor.submit(() -> deactivateAfter(start, actor, first.id())));
			attempts.add(executor.submit(() -> deactivateAfter(start, actor, second.id())));
			start.countDown();

			List<Throwable> failures = java.util.Arrays.asList(
					result(attempts.get(0)), result(attempts.get(1))).stream()
					.filter(java.util.Objects::nonNull).toList();
			assertEquals(1, failures.size());
			assertInstanceOf(LastOwnerException.class, failures.getFirst());
			assertEquals(1, jdbc.queryForObject("""
					select count(*) from identity.app_user u
					join identity.user_role ur on ur.user_id = u.id
					join identity.role r on r.id = ur.role_id
					where u.active = true and r.code = 'OWNER'
					""", Integer.class));
		} finally {
			executor.shutdownNow();
		}
	}

	private Throwable deactivateAfter(CountDownLatch start, Actor actor, UUID userId) {
		try {
			start.await();
			userManagement.updateStatus(actor, userId, false, UUID.randomUUID());
			return null;
		} catch (Throwable failure) {
			return failure;
		}
	}

	private Throwable result(Future<Throwable> attempt) throws InterruptedException, ExecutionException {
		return attempt.get();
	}

	private User owner(String email, Role ownerRole) {
		return User.createManaged(UUID.randomUUID(), NormalizedEmail.of(email),
				new PasswordHash("{bcrypt}encoded"), Set.of(ownerRole), NOW);
	}

	private PasswordInput password() {
		return new PasswordInput("correct horse battery staple".toCharArray());
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class Dependencies {

		@Bean PasswordHashingPort passwordHashing() {
			return raw -> new PasswordHash("{bcrypt}encoded");
		}

		@Bean BusinessMessagePublisher messages() {
			return org.mockito.Mockito.mock(BusinessMessagePublisher.class);
		}

		@Bean SessionPort sessions() {
			return org.mockito.Mockito.mock(SessionPort.class);
		}

		@Bean UuidGenerator uuids() {
			return UUID::randomUUID;
		}

		@Bean Clock clock() {
			return Clock.fixed(NOW, ZoneOffset.UTC);
		}
	}
}
