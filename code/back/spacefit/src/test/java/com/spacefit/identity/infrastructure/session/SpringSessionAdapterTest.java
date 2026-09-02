package com.spacefit.identity.infrastructure.session;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import com.spacefit.identity.infrastructure.security.IdentityPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringSessionAdapterTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@AfterEach
	void cleanThreadState() {
		RequestContextHolder.resetRequestAttributes();
		SecurityContextHolder.clearContext();
	}

	@Test
	void rotatesExistingSessionStoresSafeIdentityAndInvalidatesOnLogout() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpSession originalSession = (MockHttpSession) request.getSession(true);
		String originalId = originalSession.getId();
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
		SpringSessionAdapter adapter = new SpringSessionAdapter(Clock.fixed(NOW, ZoneOffset.UTC));
		User user = customer();
		UUID customerId = UUID.randomUUID();

		AuthSessionView established = adapter.establishOrRotate(user, customerId);

		assertNotEquals(originalId, request.getSession(false).getId());
		assertEquals(user.id(), established.userId());
		assertEquals(customerId, established.customerId());
		assertTrue(adapter.current().isPresent());
		IdentityPrincipal storedPrincipal = (IdentityPrincipal) SecurityContextHolder.getContext()
				.getAuthentication().getPrincipal();
		assertNull(storedPrincipal.getPassword());

		adapter.invalidate();

		assertTrue(originalSession.isInvalid());
		assertFalse(adapter.current().isPresent());
	}

	private static User customer() {
		Permission permission = new Permission(UUID.randomUUID(), PermissionCode.CATALOG_READ, "Read catalog");
		Role customer = new Role(UUID.randomUUID(), RoleCode.CUSTOMER, "Customer", true, Set.of(permission));
		return User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("customer@spacefit.com"),
				new PasswordHash("{bcrypt}$2a$12$01234567890123456789012345678901234567890123456789012"), customer, NOW);
	}
}
