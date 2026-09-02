package com.spacefit.identity.application;

import com.spacefit.identity.application.model.OwnerBootstrapCommand;
import com.spacefit.identity.application.model.OwnerBootstrapResult;
import com.spacefit.identity.application.model.PasswordInput;
import com.spacefit.identity.domain.audit.AuditAction;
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

class BootstrapFirstOwnerTest {

	@Test
	void disabledBootstrapDoesNothing() {
		var context = context();

		var result = context.useCase.bootstrap(new OwnerBootstrapCommand(false, null, null, null));

		assertEquals(OwnerBootstrapResult.Status.DISABLED, result.status());
		assertEquals(0, context.users.all().size());
	}

	@Test
	void createsAndAuditsTheFirstOwnerExactlyOnce() {
		var context = context();
		OwnerBootstrapCommand command = new OwnerBootstrapCommand(true, "owner@example.com", password(), UUID.randomUUID());

		var created = context.useCase.bootstrap(command);
		var repeated = context.useCase.bootstrap(command);

		assertEquals(OwnerBootstrapResult.Status.CREATED, created.status());
		assertEquals(OwnerBootstrapResult.Status.ALREADY_EXISTS, repeated.status());
		assertEquals(1, context.users.all().size());
		assertEquals(1, context.audits.all().size());
		assertEquals(AuditAction.OWNER_BOOTSTRAPPED, context.audits.all().getFirst().action());
		assertEquals(command.correlationId(), context.audits.all().getFirst().correlationId());
	}

	@Test
	void enabledBootstrapFailsFastWhenConfigurationIsIncomplete() {
		var context = context();

		assertThrows(BootstrapConfigurationException.class,
				() -> context.useCase.bootstrap(new OwnerBootstrapCommand(true, null, null, null)));
	}

	private Context context() {
		var users = new ApplicationTestFixtures.Users();
		var audits = new ApplicationTestFixtures.Audits();
		Clock clock = Clock.fixed(Instant.parse("2026-09-02T15:00:00Z"), ZoneOffset.UTC);
		var auditService = new AuditApplicationService(audits, UUID::randomUUID, clock);
		var useCase = new BootstrapFirstOwner(users, new ApplicationTestFixtures.Roles(role(RoleCode.OWNER)),
				raw -> new PasswordHash("{bcrypt}encoded"), auditService, UUID::randomUUID, clock);
		return new Context(users, audits, useCase);
	}

	private PasswordInput password() {
		return new PasswordInput("correct horse battery staple".toCharArray());
	}

	private record Context(ApplicationTestFixtures.Users users, ApplicationTestFixtures.Audits audits,
			BootstrapFirstOwner useCase) { }
}
