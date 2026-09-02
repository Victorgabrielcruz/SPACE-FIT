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
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
		@SuppressWarnings("unchecked")
		FindByIndexNameSessionRepository<Session> sessions = mock(FindByIndexNameSessionRepository.class);
		SpringSessionAdapter adapter = new SpringSessionAdapter(Clock.fixed(NOW, ZoneOffset.UTC), sessions);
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
		assertEquals(user.email().value(), request.getSession(false).getAttribute(
				FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME));

		adapter.invalidate();

		assertTrue(originalSession.isInvalid());
		assertFalse(adapter.current().isPresent());
	}

	@Test
	void invalidatesEveryPersistedSessionForADeactivatedPrincipal() {
		@SuppressWarnings("unchecked")
		FindByIndexNameSessionRepository<Session> sessions = mock(FindByIndexNameSessionRepository.class);
		Session first = mock(Session.class);
		Session second = mock(Session.class);
		when(sessions.findByPrincipalName("customer@spacefit.com"))
				.thenReturn(java.util.Map.of("session-1", first, "session-2", second));
		SpringSessionAdapter adapter = new SpringSessionAdapter(Clock.fixed(NOW, ZoneOffset.UTC), sessions);

		adapter.invalidateAllForPrincipal("customer@spacefit.com");

		verify(sessions).deleteById("session-1");
		verify(sessions).deleteById("session-2");
	}

	private static User customer() {
		Permission permission = new Permission(UUID.randomUUID(), PermissionCode.CATALOG_READ, "Read catalog");
		Role customer = new Role(UUID.randomUUID(), RoleCode.CUSTOMER, "Customer", true, Set.of(permission));
		return User.registerCustomer(UUID.randomUUID(), NormalizedEmail.of("customer@spacefit.com"),
				new PasswordHash("{bcrypt}$2a$12$01234567890123456789012345678901234567890123456789012"), customer, NOW);
	}
}
