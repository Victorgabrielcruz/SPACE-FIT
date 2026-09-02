package com.spacefit.identity.infrastructure.security;

import com.spacefit.shared.CurrentActor;
import com.spacefit.shared.CurrentActorView;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.stream.Collectors;

@Component
final class SpringSecurityCurrentActor implements CurrentActor {

	@Override
	public Optional<CurrentActorView> find() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()
				|| !(authentication.getPrincipal() instanceof IdentityPrincipal principal)) {
			return Optional.empty();
		}
		return Optional.of(new CurrentActorView(principal.userId(), authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority).collect(Collectors.toUnmodifiableSet())));
	}
}
