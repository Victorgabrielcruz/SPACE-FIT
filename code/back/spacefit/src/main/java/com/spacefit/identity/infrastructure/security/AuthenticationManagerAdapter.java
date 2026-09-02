package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.port.AuthenticationPort;
import com.spacefit.identity.domain.user.NormalizedEmail;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
final class AuthenticationManagerAdapter implements AuthenticationPort {

	private final AuthenticationManager authenticationManager;

	AuthenticationManagerAdapter(IdentityAuthenticationProvider provider) {
		this.authenticationManager = new ProviderManager(provider);
	}

	@Override
	public boolean authenticate(NormalizedEmail email, char[] rawPassword) {
		try {
			Authentication request = UsernamePasswordAuthenticationToken.unauthenticated(email.value(), rawPassword);
			Authentication authenticated = authenticationManager.authenticate(request);
			SecurityContext context = SecurityContextHolder.createEmptyContext();
			context.setAuthentication(authenticated);
			SecurityContextHolder.setContext(context);
			return true;
		} catch (AuthenticationException exception) {
			SecurityContextHolder.clearContext();
			return false;
		}
	}
}
