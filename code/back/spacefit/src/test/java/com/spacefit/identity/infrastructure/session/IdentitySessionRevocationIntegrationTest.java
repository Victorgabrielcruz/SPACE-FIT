package com.spacefit.identity.infrastructure.session;

import com.spacefit.identity.application.UserManagementService;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.ActorType;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import com.spacefit.identity.infrastructure.security.IdentityPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {"spring.docker.compose.enabled=false",
		"spacefit.messaging.dispatch-interval=1h"})
class IdentitySessionRevocationIntegrationTest {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
			.withDatabaseName("spacefit_identity_session_test")
			.withUsername("spacefit")
			.withPassword("spacefit_test");

	@Autowired UserManagementService userManagement;
	@Autowired UserRepository users;
	@Autowired RoleRepository roles;
	@Autowired JdbcIndexedSessionRepository sessions;
	@Autowired JdbcTemplate jdbc;

	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void revokesEveryExistingJdbcSessionAfterRoleDowngradeAndAuditsWithoutSecrets() {
		Role owner = roles.findByCode(RoleCode.OWNER).orElseThrow();
		Role customer = roles.findByCode(RoleCode.CUSTOMER).orElseThrow();
		User target = users.save(User.createManaged(UUID.randomUUID(),
				NormalizedEmail.of("session-target@example.com"), new PasswordHash("{bcrypt}encoded"),
				Set.of(owner, customer), Instant.now()));
		User administrator = users.save(User.createManaged(UUID.randomUUID(),
				NormalizedEmail.of("session-admin@example.com"), new PasswordHash("{bcrypt}encoded"),
				Set.of(owner), Instant.now()));
		String firstSessionId = createSession(target);
		String secondSessionId = createSession(target);
		assertEquals(2, sessions.findByPrincipalName(target.email().value()).size());
		assertTrue(storedPrincipalHasPermission(firstSessionId, PermissionCode.USER_MANAGE));
		assertTrue(storedPrincipalHasPermission(secondSessionId, PermissionCode.USER_MANAGE));

		IdentityPrincipal actorPrincipal = IdentityPrincipal.from(administrator, Clock.systemUTC()).withoutCredentials();
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
				actorPrincipal, null, actorPrincipal.getAuthorities()));
		UUID correlationId = UUID.randomUUID();
		userManagement.replaceRoles(new Actor(administrator.id(), ActorType.USER,
				Set.of(PermissionCode.USER_MANAGE)), target.id(), Set.of(RoleCode.CUSTOMER), correlationId);

		assertNull(sessions.findById(firstSessionId));
		assertNull(sessions.findById(secondSessionId));
		assertTrue(sessions.findByPrincipalName(target.email().value()).isEmpty());
		assertFalse(users.findById(target.id()).orElseThrow().roles().stream()
				.anyMatch(role -> role.code() == RoleCode.OWNER));
		String metadata = jdbc.queryForObject("""
				select metadata::text from identity.audit_log
				where action = 'USER_ROLE_CHANGED' and resource_id = ? and correlation_id = ?
				""", String.class, target.id().toString(), correlationId);
		assertTrue(metadata.contains("CUSTOMER"));
		assertFalse(metadata.contains(firstSessionId));
		assertFalse(metadata.contains(secondSessionId));
	}

	private String createSession(User target) {
		Session session = sessions.createSession();
		IdentityPrincipal principal = IdentityPrincipal.from(target, Clock.systemUTC()).withoutCredentials();
		SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
		securityContext.setAuthentication(new UsernamePasswordAuthenticationToken(
				principal, null, principal.getAuthorities()));
		session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext);
		session.setAttribute(FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME, principal.getUsername());
		sessionRepository().save(session);
		return session.getId();
	}

	private boolean storedPrincipalHasPermission(String sessionId, PermissionCode permission) {
		Session session = sessions.findById(sessionId);
		SecurityContext context = session
				.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
		return context.getAuthentication().getAuthorities().stream()
				.anyMatch(authority -> authority.getAuthority().equals(permission.name()));
	}

	@SuppressWarnings("unchecked")
	private FindByIndexNameSessionRepository<Session> sessionRepository() {
		return (FindByIndexNameSessionRepository<Session>) (FindByIndexNameSessionRepository<?>) sessions;
	}
}
