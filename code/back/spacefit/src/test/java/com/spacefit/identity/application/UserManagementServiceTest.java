package com.spacefit.identity.application;

import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.LastOwnerException;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static com.spacefit.identity.application.ApplicationTestFixtures.actor;
import static com.spacefit.identity.application.ApplicationTestFixtures.role;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserManagementServiceTest {

	private static final Instant NOW = Instant.parse("2026-09-02T15:00:00Z");

	@Test
	void listsAndGetsUsersOnlyWithUserManagePermission() {
		var context = context();
		context.users.save(customer());

		assertEquals(1, context.service.list(actor(PermissionCode.USER_MANAGE),
				new UserSearchCriteria(null, null, null), new PageRequest(0, 20)).totalElements());
		assertThrows(ApplicationAccessDeniedException.class,
				() -> context.service.list(actor(PermissionCode.CATALOG_READ),
						new UserSearchCriteria(null, null, null), new PageRequest(0, 20)));
	}

	@Test
	void statusChangeIsPersistedAndAudited() {
		var context = context();
		User customer = customer();
		context.users.save(customer);
		UUID correlationId = UUID.randomUUID();

		context.service.updateStatus(actor(PermissionCode.USER_MANAGE), customer.id(), false, correlationId);

		assertFalse(customer.active());
		assertEquals(AuditAction.USER_STATUS_CHANGED, context.audits.all().getFirst().action());
		assertEquals(correlationId, context.audits.all().getFirst().correlationId());
		assertEquals(java.util.List.of(customer.email().value()), context.sessions.invalidatedPrincipals());
	}

	@Test
	void roleReplacementIsSafeAndAudited() {
		var context = context();
		User customer = customer();
		context.users.save(customer);
		UUID correlationId = UUID.randomUUID();

		context.service.replaceRoles(actor(PermissionCode.USER_MANAGE), customer.id(),
				Set.of(RoleCode.OWNER), correlationId);

		assertTrue(customer.hasRole(RoleCode.OWNER));
		assertEquals(AuditAction.USER_ROLE_CHANGED, context.audits.all().getFirst().action());
		assertEquals(correlationId, context.audits.all().getFirst().correlationId());
		assertEquals(java.util.List.of(customer.email().value()), context.sessions.invalidatedPrincipals());
	}

	@Test
	void oldSessionLosesRemovedPermissionAndAuditContainsNoSessionSecret() {
		var context = context();
		User target = User.createManaged(UUID.randomUUID(), NormalizedEmail.of("target@example.com"),
				new PasswordHash("{bcrypt}encoded"),
				Set.of(role(RoleCode.OWNER, PermissionCode.USER_MANAGE), role(RoleCode.CUSTOMER)), NOW);
		context.users.save(target);
		context.users.save(User.createManaged(UUID.randomUUID(), NormalizedEmail.of("other-owner@example.com"),
				new PasswordHash("{bcrypt}encoded"), Set.of(role(RoleCode.OWNER, PermissionCode.USER_MANAGE)), NOW));
		assertTrue(context.sessions.establishOrRotate(target, null).permissions().contains(PermissionCode.USER_MANAGE));

		context.service.replaceRoles(actor(PermissionCode.USER_MANAGE), target.id(),
				Set.of(RoleCode.CUSTOMER), UUID.randomUUID());

		assertFalse(context.sessions.current().isPresent());
		assertEquals(java.util.List.of(target.email().value()), context.sessions.invalidatedPrincipals());
		assertEquals(AuditAction.USER_ROLE_CHANGED, context.audits.all().getFirst().action());
		assertEquals("CUSTOMER", context.audits.all().getFirst().metadata().get("newRoles"));
		assertTrue(context.audits.all().getFirst().metadata().keySet().stream()
				.noneMatch(key -> key.toLowerCase().contains("session") || key.toLowerCase().contains("token")));
	}

	@Test
	void unchangedRolesDoNotRevokeSessionsOrCreateAudit() {
		var context = context();
		User customer = customer();
		context.users.save(customer);
		context.sessions.establishOrRotate(customer, null);

		context.service.replaceRoles(actor(PermissionCode.USER_MANAGE), customer.id(),
				Set.of(RoleCode.CUSTOMER), UUID.randomUUID());

		assertTrue(context.sessions.current().isPresent());
		assertTrue(context.sessions.invalidatedPrincipals().isEmpty());
		assertTrue(context.audits.all().isEmpty());
	}

	@Test
	void cannotDeactivateLastOwner() {
		var context = context();
		User owner = User.createManaged(UUID.randomUUID(), NormalizedEmail.of("owner@example.com"),
				new PasswordHash("{bcrypt}encoded"), Set.of(role(RoleCode.OWNER, PermissionCode.USER_MANAGE)), NOW);
		context.users.save(owner);

		assertThrows(LastOwnerException.class,
				() -> context.service.updateStatus(actor(PermissionCode.USER_MANAGE), owner.id(), false, UUID.randomUUID()));
	}

	private Context context() {
		var users = new ApplicationTestFixtures.Users();
		var roles = new ApplicationTestFixtures.Roles(role(RoleCode.CUSTOMER),
				role(RoleCode.OWNER, PermissionCode.USER_MANAGE, PermissionCode.AUDIT_READ));
		var audits = new ApplicationTestFixtures.Audits();
		var auditService = new AuditApplicationService(audits, UUID::randomUUID, fixedClock());
		var sessions = new ApplicationTestFixtures.Sessions();
		return new Context(users, audits, sessions,
				new UserManagementService(users, roles, auditService, sessions, fixedClock()));
	}

	private User customer() {
		return User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("customer@example.com"),
				new PasswordHash("{bcrypt}encoded"), role(RoleCode.CUSTOMER), NOW);
	}

	private Clock fixedClock() { return Clock.fixed(NOW, ZoneOffset.UTC); }

	private record Context(ApplicationTestFixtures.Users users, ApplicationTestFixtures.Audits audits,
			ApplicationTestFixtures.Sessions sessions,
			UserManagementService service) { }
}
