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
	void createsPendingCustomerUserAndPublishesRegistrationMessage() {
		var users = new ApplicationTestFixtures.Users();
		var messages = new ApplicationTestFixtures.Messages();
		UUID userId = UUID.randomUUID();
		RegisterCustomerAccount useCase = new RegisterCustomerAccount(users,
				new ApplicationTestFixtures.Roles(role(RoleCode.CUSTOMER)), raw -> new PasswordHash("{bcrypt}encoded"),
				messages, () -> userId, fixedClock());
		var command = new RegisterCustomerCommand(" Maria@Example.COM ", password(), "Maria Silva", null, UUID.randomUUID());

		var registration = useCase.register(command);

		assertEquals(userId, registration.userId());
		assertEquals(com.spacefit.identity.domain.user.CustomerRegistrationStatus.PENDING, registration.status());
		assertEquals("maria@example.com", users.all().iterator().next().email().value());
		assertTrue(!users.all().iterator().next().active());
		assertEquals(1, messages.publications());
		assertEquals(com.spacefit.messaging.RegistrationMessageTypes.CUSTOMER_REGISTRATION_REQUESTED,
				messages.lastEventType());
	}

	@Test
	void rejectsAnAlreadyRegisteredEmailBeforeCreatingCustomer() {
		var users = new ApplicationTestFixtures.Users();
		var roles = new ApplicationTestFixtures.Roles(role(RoleCode.CUSTOMER));
		var messages = new ApplicationTestFixtures.Messages();
		RegisterCustomerAccount useCase = new RegisterCustomerAccount(users, roles,
				raw -> new PasswordHash("{bcrypt}encoded"), messages, UUID::randomUUID, fixedClock());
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
