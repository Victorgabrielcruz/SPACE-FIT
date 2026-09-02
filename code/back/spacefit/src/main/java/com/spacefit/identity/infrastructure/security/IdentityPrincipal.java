package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.model.AuthenticatedIdentity;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.time.Clock;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class IdentityPrincipal implements UserDetails, AuthenticatedIdentity {

	@Serial
	private static final long serialVersionUID = 1L;

	private final UUID userId;
	private final String email;
	private final transient String passwordHash;
	private final boolean active;
	private final boolean accountNonLocked;
	private final Set<RoleCode> roles;
	private final Set<PermissionCode> permissions;
	private final Set<GrantedAuthority> authorities;

	private IdentityPrincipal(UUID userId, String email, String passwordHash, boolean active,
			boolean accountNonLocked, Set<RoleCode> roles, Set<PermissionCode> permissions) {
		this.userId = userId;
		this.email = email;
		this.passwordHash = passwordHash;
		this.active = active;
		this.accountNonLocked = accountNonLocked;
		this.roles = Set.copyOf(roles);
		this.permissions = Set.copyOf(permissions);
		LinkedHashSet<GrantedAuthority> mappedAuthorities = new LinkedHashSet<>();
		roles.forEach(role -> mappedAuthorities.add(new SimpleGrantedAuthority("ROLE_" + role.name())));
		permissions.forEach(permission -> mappedAuthorities.add(new SimpleGrantedAuthority(permission.name())));
		this.authorities = Set.copyOf(mappedAuthorities);
	}

	public static IdentityPrincipal from(User user, Clock clock) {
		Set<RoleCode> roles = user.roles().stream().map(role -> role.code()).collect(java.util.stream.Collectors.toSet());
		Set<PermissionCode> permissions = user.roles().stream()
				.flatMap(role -> role.permissions().stream())
				.map(permission -> permission.code())
				.collect(java.util.stream.Collectors.toSet());
		return new IdentityPrincipal(user.id(), user.email().value(), user.passwordHash().value(), user.active(),
				!user.isLockedAt(clock.instant()), roles, permissions);
	}

	public UUID userId() {
		return userId;
	}

	public Set<RoleCode> roles() {
		return roles;
	}

	public Set<PermissionCode> permissions() {
		return permissions;
	}

	public IdentityPrincipal withoutCredentials() {
		return new IdentityPrincipal(userId, email, null, active, accountNonLocked, roles, permissions);
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return authorities;
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return email;
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	@Override
	public boolean isAccountNonLocked() {
		return accountNonLocked;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	@Override
	public boolean isEnabled() {
		return active;
	}

	@Override
	public String toString() {
		return "IdentityPrincipal[userId=" + userId + ", roles=" + roles + "]";
	}
}
