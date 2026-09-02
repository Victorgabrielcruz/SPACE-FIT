package com.spacefit.identity.application;

import com.spacefit.identity.application.model.LoginCommand;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static com.spacefit.identity.application.ApplicationTestFixtures.role;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-02T15:00:00Z");

	@Test
	void successfulLoginResetsCountersAndRotatesSession() {
		var users = new ApplicationTestFixtures.Users();
		User user = customer();
		user.recordLoginFailure(NOW.minusSeconds(10), 5, Duration.ofMinutes(15));
		users.save(user);
		var sessions = new ApplicationTestFixtures.Sessions();
		var customers = new ApplicationTestFixtures.Customers();
		UUID customerId = customers.createForUser(user.id(), "Maria", null, UUID.randomUUID());
		AuthenticationService service = service(users, sessions, customers, true);

		var result = service.login(login());

		assertEquals(user.id(), result.userId());
		assertEquals(customerId, result.customerId());
		assertEquals(0, user.failedLoginAttempts());
		assertEquals(NOW, user.lastLoginAt());
		assertEquals(1, sessions.rotations());
	}

	@Test
	void invalidPasswordIncrementsCounterAndReturnsGenericError() {
		var users = new ApplicationTestFixtures.Users();
		User user = customer();
		users.save(user);

		assertThrows(InvalidCredentialsException.class,
				() -> service(users, new ApplicationTestFixtures.Sessions(), new ApplicationTestFixtures.Customers(), false)
						.login(login()));
		assertEquals(1, user.failedLoginAttempts());
	}

	@Test
	void unknownEmailAlsoCallsAuthenticatorAndReturnsTheSameError() {
		var users = new ApplicationTestFixtures.Users();
		boolean[] authenticationCalled = {false};
		AuthenticationService service = new AuthenticationService(users, (email, password) -> {
			authenticationCalled[0] = true;
			return false;
		}, new ApplicationTestFixtures.Sessions(), new ApplicationTestFixtures.Customers(), fixedClock(), 5,
				Duration.ofMinutes(15));

		assertThrows(InvalidCredentialsException.class, () -> service.login(login()));
		assertTrue(authenticationCalled[0]);
	}

	@Test
	void repeatedFailuresLockTheAccountWithoutChangingThePublicError() {
		var users = new ApplicationTestFixtures.Users();
		User user = customer();
		users.save(user);
		AuthenticationService service = service(users, new ApplicationTestFixtures.Sessions(),
				new ApplicationTestFixtures.Customers(), false);

		for (int attempt = 0; attempt < 5; attempt++) {
			InvalidCredentialsException failure = assertThrows(InvalidCredentialsException.class,
					() -> service.login(login()));
			assertEquals("Invalid email or password", failure.getMessage());
		}

		assertTrue(user.isLockedAt(NOW));
		InvalidCredentialsException locked = assertThrows(InvalidCredentialsException.class,
				() -> service.login(login()));
		assertEquals("Invalid email or password", locked.getMessage());
	}

	@Test
	void logoutInvalidatesCurrentSession() {
		var users = new ApplicationTestFixtures.Users();
		users.save(customer());
		var sessions = new ApplicationTestFixtures.Sessions();
		AuthenticationService service = service(users, sessions, new ApplicationTestFixtures.Customers(), true);
		service.login(login());

		service.logout();

		assertThrows(UnauthenticatedException.class, service::getCurrentSession);
	}

	private AuthenticationService service(ApplicationTestFixtures.Users users,
			ApplicationTestFixtures.Sessions sessions, ApplicationTestFixtures.Customers customers, boolean result) {
		return new AuthenticationService(users, (email, password) -> result, sessions, customers,
				fixedClock(), 5, Duration.ofMinutes(15));
	}

	private User customer() {
		return User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("maria@example.com"),
				new PasswordHash("{bcrypt}encoded"), role(RoleCode.CUSTOMER), NOW.minusSeconds(60));
	}

	private LoginCommand login() {
		return new LoginCommand("maria@example.com",
				new PasswordInput("correct horse battery staple".toCharArray()), UUID.randomUUID());
	}

	private Clock fixedClock() { return Clock.fixed(NOW, ZoneOffset.UTC); }
}
