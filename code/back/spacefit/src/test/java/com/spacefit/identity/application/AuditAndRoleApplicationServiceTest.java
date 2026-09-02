package com.spacefit.identity.application;

import com.spacefit.identity.application.model.AuditSearchCriteria;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static com.spacefit.identity.application.ApplicationTestFixtures.actor;
import static com.spacefit.identity.application.ApplicationTestFixtures.role;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuditAndRoleApplicationServiceTest {

	@Test
	void recordsAndSearchesAuditWithPermission() {
		var repository = new ApplicationTestFixtures.Audits();
		AuditApplicationService service = new AuditApplicationService(repository, UUID::randomUUID, fixedClock());
		UUID actorId = UUID.randomUUID();
		UUID correlationId = UUID.randomUUID();
		service.record(actorId, AuditAction.PRODUCT_DEACTIVATED, "PRODUCT", UUID.randomUUID().toString(),
				correlationId, Map.of("reason", "Discontinued"));

		var result = service.search(actor(PermissionCode.AUDIT_READ),
				new AuditSearchCriteria(actorId, null, null, null, null, null), new PageRequest(0, 20));

		assertEquals(1, result.totalElements());
		assertEquals(actorId, result.content().getFirst().userId());
		assertEquals(correlationId, result.content().getFirst().correlationId());
		assertThrows(ApplicationAccessDeniedException.class,
				() -> service.search(actor(PermissionCode.CATALOG_READ),
						new AuditSearchCriteria(null, null, null, null, null, null), new PageRequest(0, 20)));
	}

	@Test
	void listsRoleAndPermissionCatalogWithUserManage() {
		RoleQueryService service = new RoleQueryService(new ApplicationTestFixtures.Roles(
				role(RoleCode.CUSTOMER, PermissionCode.CATALOG_READ),
				role(RoleCode.OWNER, PermissionCode.USER_MANAGE)));

		var result = service.list(actor(PermissionCode.USER_MANAGE));

		assertEquals(2, result.size());
		assertThrows(ApplicationAccessDeniedException.class,
				() -> service.list(actor(PermissionCode.CATALOG_READ)));
	}

	private Clock fixedClock() {
		return Clock.fixed(Instant.parse("2026-09-02T15:00:00Z"), ZoneOffset.UTC);
	}
}
