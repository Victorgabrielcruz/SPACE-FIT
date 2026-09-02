package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthenticationInfrastructureTest {

	private static final Instant NOW = Instant.parse("2026-09-02T12:00:00Z");

	@Test
	void authenticatesAndMapsRolesAndPermissionsWithoutExposingHashInDiagnostics() {
		PasswordEncoder encoder = new BCryptPasswordEncoder(4);
		User user = owner(encoder.encode("correct horse battery staple"));
		UserRepository users = mock(UserRepository.class);
		when(users.findByEmail(NormalizedEmail.of("owner@spacefit.com"))).thenReturn(Optional.of(user));
		IdentityUserDetailsService details = new IdentityUserDetailsService(users,
				Clock.fixed(NOW, ZoneOffset.UTC));
		IdentityAuthenticationProvider provider = new IdentityAuthenticationProvider(details, encoder);

		Authentication result = provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
				"owner@spacefit.com", "correct horse battery staple".toCharArray()));

		assertTrue(result.isAuthenticated());
		IdentityPrincipal principal = assertInstanceOf(IdentityPrincipal.class, result.getPrincipal());
		assertTrue(principal.roles().contains(RoleCode.OWNER));
		assertTrue(principal.permissions().contains(PermissionCode.USER_MANAGE));
		assertTrue(principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_OWNER")));
		assertNull(principal.getPassword());
		assertFalse(principal.toString().contains(user.passwordHash().value()));
		assertFalse(principal.toString().contains(user.email().value()));
	}

	@Test
	void rejectsUnknownAndWrongCredentialsWithTheSameGenericFailure() {
		PasswordEncoder encoder = new BCryptPasswordEncoder(4);
		UserRepository users = mock(UserRepository.class);
		when(users.findByEmail(NormalizedEmail.of("owner@spacefit.com")))
				.thenReturn(Optional.of(owner(encoder.encode("correct horse battery staple"))));
		when(users.findByEmail(NormalizedEmail.of("missing@spacefit.com"))).thenReturn(Optional.empty());
		IdentityAuthenticationProvider provider = new IdentityAuthenticationProvider(
				new IdentityUserDetailsService(users, Clock.fixed(NOW, ZoneOffset.UTC)), encoder);

		BadCredentialsException wrong = assertThrows(BadCredentialsException.class, () -> provider.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(
						"owner@spacefit.com", "incorrect password value".toCharArray())));
		BadCredentialsException missing = assertThrows(BadCredentialsException.class, () -> provider.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(
						"missing@spacefit.com", "incorrect password value".toCharArray())));

		assertTrue(wrong.getMessage().equals(missing.getMessage()));
	}

	private static User owner(String passwordHash) {
		Permission permission = new Permission(UUID.randomUUID(), PermissionCode.USER_MANAGE, "Manage users");
		Role owner = new Role(UUID.randomUUID(), RoleCode.OWNER, "Owner", true, Set.of(permission));
		return User.createManaged(UUID.randomUUID(), NormalizedEmail.of("owner@spacefit.com"),
				new PasswordHash(passwordHash), Set.of(owner), NOW);
	}
}
