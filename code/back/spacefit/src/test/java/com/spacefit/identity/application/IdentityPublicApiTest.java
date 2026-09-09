package com.spacefit.identity.application;

import com.spacefit.identity.IdentityQueryApi;
import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import com.spacefit.shared.AuditApi;
import com.spacefit.shared.AuditCommand;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.spacefit.identity.application.ApplicationTestFixtures.role;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdentityPublicApiTest {

	private static final Instant NOW = Instant.parse("2026-09-02T15:00:00Z");

	@Test
	void exposesOnlyTheMinimumUserStatusProjection() {
		var users = new ApplicationTestFixtures.Users();
		User user = User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("customer@example.com"),
				new PasswordHash("{bcrypt}encoded"), role(RoleCode.CUSTOMER, PermissionCode.CATALOG_READ), NOW);
		users.save(user);
		IdentityQueryApi api = new IdentityQueryService(users);

		var status = api.findUserStatus(user.id()).orElseThrow();

		assertEquals(user.id(), status.userId());
		assertTrue(status.active());
		assertEquals(Set.of("CUSTOMER"), status.roles());
		assertEquals(Set.of("CATALOG_READ"), status.permissions());
		assertFalse(status.toString().contains(user.email().value()));
		assertFalse(status.toString().contains(user.passwordHash().value()));
	}

	@Test
	void sharedAuditApiKeepsIdentityAsOwnerOfActionsAndValidation() {
		var repository = new ApplicationTestFixtures.Audits();
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		AuditApi api = new IdentityAuditApiAdapter(new AuditApplicationService(repository, UUID::randomUUID, clock));
		UUID correlationId = UUID.randomUUID();

		api.record(new AuditCommand(UUID.randomUUID(), AuditAction.PRODUCT_DEACTIVATED.name(),
				"PRODUCT", UUID.randomUUID().toString(), correlationId,
				Map.of("reason", "discontinued", "productId", UUID.randomUUID().toString())));

		assertEquals(1, repository.all().size());
		assertEquals(correlationId, repository.all().getFirst().correlationId());
		api.record(new AuditCommand(UUID.randomUUID(), AuditAction.PRODUCT_DELETED.name(),
				"PRODUCT", UUID.randomUUID().toString(), correlationId, Map.of("productName", "Camiseta")));
		assertEquals(AuditAction.PRODUCT_DELETED, repository.all().getLast().action());
		assertThrows(DomainValidationException.class, () -> api.record(new AuditCommand(null,
				"ARBITRARY_ACTION", "USER", UUID.randomUUID().toString(), correlationId, Map.of())));
	}
}
