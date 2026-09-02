package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthorizationDomainTest {

	@Test
	void activeRoleGrantsItsPermissions() {
		Permission permission = permission(PermissionCode.USER_MANAGE);
		Role owner = new Role(UUID.randomUUID(), RoleCode.OWNER, "Store owner", true, Set.of(permission));

		assertTrue(owner.grants(PermissionCode.USER_MANAGE));
		assertFalse(owner.grants(PermissionCode.REPORT_READ));
	}

	@Test
	void inactiveRoleCannotBeAssigned() {
		Role inactive = new Role(UUID.randomUUID(), RoleCode.CUSTOMER, "Customer", false, Set.of());

		assertThrows(InactiveRoleException.class, inactive::requireActive);
	}

	@Test
	void futureRoleCannotBeActivatedInTheMvp() {
		assertThrows(DomainValidationException.class,
				() -> new Role(UUID.randomUUID(), RoleCode.MANAGER, "Manager", true, Set.of()));
	}

	@Test
	void permissionIdentityIsItsStableCode() {
		Permission first = permission(PermissionCode.AUDIT_READ);
		Permission second = new Permission(UUID.randomUUID(), PermissionCode.AUDIT_READ, "Another description");

		assertTrue(Set.of(first).contains(second));
	}

	private Permission permission(PermissionCode code) {
		return new Permission(UUID.randomUUID(), code, code.name());
	}
}
