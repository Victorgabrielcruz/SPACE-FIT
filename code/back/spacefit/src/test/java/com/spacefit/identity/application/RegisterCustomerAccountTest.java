package com.spacefit.identity.application;

import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.PasswordHash;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static com.spacefit.identity.application.ApplicationTestFixtures.role;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.spacefit.identity.domain.DomainValidationException;

class RegisterCustomerAccountTest {

	@Test
	void createsCustomerUserAndAuthenticatedSession() {
		var users = new ApplicationTestFixtures.Users();
		var sessions = new ApplicationTestFixtures.Sessions();
		var customers = new ApplicationTestFixtures.Customers();
		UUID userId = UUID.randomUUID();
		RegisterCustomerAccount useCase = new RegisterCustomerAccount(users,
				new ApplicationTestFixtures.Roles(role(RoleCode.CUSTOMER)), raw -> new PasswordHash("{bcrypt}encoded"),
				customers, sessions, () -> userId, fixedClock());
		var command = new RegisterCustomerCommand(" Maria@Example.COM ", password(), "Maria Silva", null, UUID.randomUUID());

		var session = useCase.register(command);

		assertEquals(userId, session.userId());
		assertTrue(session.roles().contains(RoleCode.CUSTOMER));
		assertEquals("maria@example.com", users.all().iterator().next().email().value());
		assertEquals(1, sessions.rotations());
		assertTrue(customers.findCustomerIdByUserId(userId).isPresent());
	}

	@Test
	void rejectsAnAlreadyRegisteredEmailBeforeCreatingCustomer() {
		var users = new ApplicationTestFixtures.Users();
		var roles = new ApplicationTestFixtures.Roles(role(RoleCode.CUSTOMER));
		var customers = new ApplicationTestFixtures.Customers();
		RegisterCustomerAccount useCase = new RegisterCustomerAccount(users, roles,
				raw -> new PasswordHash("{bcrypt}encoded"), customers, new ApplicationTestFixtures.Sessions(),
				UUID::randomUUID, fixedClock());
		var first = new RegisterCustomerCommand("maria@example.com", password(), "Maria", null, UUID.randomUUID());
		useCase.register(first);

		assertThrows(EmailAlreadyRegisteredException.class,
				() -> useCase.register(new RegisterCustomerCommand(" MARIA@example.com ", password(), "Outra", null, UUID.randomUUID())));
		assertEquals(1, users.all().size());
	}

	@Test
	void validatesPhoneAtTheApplicationBoundary() {
		assertThrows(DomainValidationException.class, () -> new RegisterCustomerCommand(
				"maria@example.com", password(), "Maria", "javascript:alert(1)", UUID.randomUUID()));
	}

	private PasswordInput password() { return new PasswordInput("correct horse battery staple".toCharArray()); }
	private Clock fixedClock() { return Clock.fixed(Instant.parse("2026-09-02T15:00:00Z"), ZoneOffset.UTC); }
}
