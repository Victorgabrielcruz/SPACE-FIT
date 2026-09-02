package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import com.spacefit.shared.CorrelationContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdentityTechnicalContextTest {

	private static final Instant NOW = Instant.parse("2026-09-02T15:00:00Z");

	@AfterEach
	void clearContexts() {
		RequestContextHolder.resetRequestAttributes();
		SecurityContextHolder.clearContext();
	}

	@Test
	void exposesASafeCurrentActorWithoutCredentials() {
		User user = owner();
		IdentityPrincipal principal = IdentityPrincipal.from(user, fixedClock()).withoutCredentials();
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
				principal, null, principal.getAuthorities()));

		var actor = new SpringSecurityCurrentActor().find().orElseThrow();

		assertEquals(user.id(), actor.userId());
		assertTrue(actor.hasAuthority("USER_MANAGE"));
		assertTrue(actor.hasAuthority("ROLE_OWNER"));
		assertFalse(actor.toString().contains(user.email().value()));
		assertFalse(actor.toString().contains(user.passwordHash().value()));
	}

	@Test
	void keepsOneCorrelationIdAcrossTheWholeHttpFlow() throws Exception {
		UUID generated = UUID.randomUUID();
		HttpCorrelationContext context = new HttpCorrelationContext(() -> generated);
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

		new CorrelationIdFilter(context).doFilter(request, response, new MockFilterChain());

		assertEquals(generated, context.correlationId());
		assertEquals(generated, request.getAttribute(CorrelationContext.REQUEST_ATTRIBUTE));
		assertEquals(generated.toString(), response.getHeader("X-Correlation-ID"));
	}

	@Test
	void replacesAnInvalidExternalCorrelationId() throws Exception {
		UUID generated = UUID.randomUUID();
		HttpCorrelationContext context = new HttpCorrelationContext(() -> generated);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X-Correlation-ID", "attacker-controlled-value");
		MockHttpServletResponse response = new MockHttpServletResponse();

		new CorrelationIdFilter(context).doFilter(request, response, new MockFilterChain());

		assertEquals(generated.toString(), response.getHeader("X-Correlation-ID"));
	}

	private User owner() {
		Permission permission = new Permission(UUID.randomUUID(), PermissionCode.USER_MANAGE, "Manage users");
		Role role = new Role(UUID.randomUUID(), RoleCode.OWNER, "Owner", true, Set.of(permission));
		return User.createManaged(UUID.randomUUID(), NormalizedEmail.of("owner@example.com"),
				new PasswordHash("{bcrypt}encoded"), Set.of(role), NOW);
	}

	private Clock fixedClock() {
		return Clock.fixed(NOW, ZoneOffset.UTC);
	}
}
