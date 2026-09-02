package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.authorization.InactiveRoleException;
import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void publicRegistrationCreatesAnActiveCustomerOnly() {
		User user = User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("Customer@Example.com"),
				new PasswordHash("{bcrypt}encoded"), role(RoleCode.CUSTOMER, true), NOW);

		assertTrue(user.active());
		assertTrue(user.hasRole(RoleCode.CUSTOMER));
		assertFalse(user.hasRole(RoleCode.OWNER));
		assertEquals(0, user.failedLoginAttempts());
		assertEquals(NOW, user.createdAt());
	}

	@Test
	void publicRegistrationRejectsOwnerRole() {
		assertThrows(DomainValidationException.class,
				() -> User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("owner@example.com"),
						new PasswordHash("{bcrypt}encoded"), role(RoleCode.OWNER, true), NOW));
	}

	@Test
	void repeatedFailuresLockTheUserForTheConfiguredDuration() {
		User user = customer();

		user.recordLoginFailure(NOW, 3, Duration.ofMinutes(15));
		user.recordLoginFailure(NOW.plusSeconds(1), 3, Duration.ofMinutes(15));
		user.recordLoginFailure(NOW.plusSeconds(2), 3, Duration.ofMinutes(15));

		assertEquals(3, user.failedLoginAttempts());
		assertEquals(NOW.plusSeconds(2).plus(Duration.ofMinutes(15)), user.lockedUntil());
		assertTrue(user.isLockedAt(NOW.plus(Duration.ofMinutes(10))));
		assertThrows(UserLockedException.class,
				() -> user.recordLoginSuccess(NOW.plus(Duration.ofMinutes(10))));
	}

	@Test
	void successfulLoginClearsExpiredLockAndFailures() {
		User user = customer();
		user.recordLoginFailure(NOW, 1, Duration.ofMinutes(15));

		Instant afterLock = NOW.plus(Duration.ofMinutes(16));
		user.recordLoginSuccess(afterLock);

		assertEquals(0, user.failedLoginAttempts());
		assertNull(user.lockedUntil());
		assertEquals(afterLock, user.lastLoginAt());
	}

	@Test
	void lastActiveOwnerCannotBeDeactivated() {
		User owner = restoredOwner();

		assertThrows(LastOwnerException.class, () -> owner.deactivate(false, NOW.plusSeconds(1)));
		assertTrue(owner.active());

		owner.deactivate(true, NOW.plusSeconds(1));
		assertFalse(owner.active());
	}

	@Test
	void lastActiveOwnerCannotLoseOwnerRole() {
		User owner = restoredOwner();

		assertThrows(LastOwnerException.class,
				() -> owner.replaceRoles(Set.of(role(RoleCode.CUSTOMER, true)), false, NOW.plusSeconds(1)));
		assertTrue(owner.hasRole(RoleCode.OWNER));
	}

	@Test
	void inactiveOrReservedRoleCannotBeAssigned() {
		User user = customer();

		assertThrows(InactiveRoleException.class,
				() -> user.replaceRoles(Set.of(role(RoleCode.CUSTOMER, false)), true, NOW.plusSeconds(1)));
	}

	@Test
	void permissionsAreDerivedFromActiveRoles() {
		Permission permission = new Permission(UUID.randomUUID(), PermissionCode.CATALOG_READ, "Read catalog");
		Role customerRole = new Role(UUID.randomUUID(), RoleCode.CUSTOMER, "Customer", true, Set.of(permission));
		User user = User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("customer@example.com"),
				new PasswordHash("{bcrypt}encoded"), customerRole, NOW);

		assertTrue(user.hasPermission(PermissionCode.CATALOG_READ));
		assertFalse(user.hasPermission(PermissionCode.USER_MANAGE));
	}

	private User customer() {
		return User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("customer@example.com"),
				new PasswordHash("{bcrypt}encoded"), role(RoleCode.CUSTOMER, true), NOW);
	}

	private User restoredOwner() {
		return User.restore(UUID.randomUUID(), NormalizedEmail.of("owner@example.com"),
				new PasswordHash("{bcrypt}encoded"), true, 0, null, null, NOW, NOW, 0,
				Set.of(role(RoleCode.OWNER, true)));
	}

	private Role role(RoleCode code, boolean active) {
		return new Role(UUID.randomUUID(), code, code.name(), active, Set.of());
	}
}
