package com.spacefit.identity.infrastructure.security;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.CharBuffer;

@Component
final class IdentityAuthenticationProvider implements AuthenticationProvider {

	private static final String INVALID_CREDENTIALS = "Invalid credentials";

	private final UserDetailsService userDetailsService;
	private final PasswordEncoder passwordEncoder;
	private final String userNotFoundPassword;

	IdentityAuthenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
		this.userDetailsService = userDetailsService;
		this.passwordEncoder = passwordEncoder;
		this.userNotFoundPassword = passwordEncoder.encode("spacefit-user-not-found-timing-value");
	}

	@Override
	public Authentication authenticate(Authentication authentication) throws AuthenticationException {
		char[] password = credentials(authentication);
		UserDetails principal;
		try {
			principal = userDetailsService.loadUserByUsername(authentication.getName());
		} catch (UsernameNotFoundException exception) {
			passwordEncoder.matches(CharBuffer.wrap(password), userNotFoundPassword);
			throw new BadCredentialsException(INVALID_CREDENTIALS);
		}
		boolean passwordMatches = passwordEncoder.matches(CharBuffer.wrap(password), principal.getPassword());
		if (!principal.isEnabled()) {
			throw new DisabledException(INVALID_CREDENTIALS);
		}
		if (!principal.isAccountNonLocked()) {
			throw new LockedException(INVALID_CREDENTIALS);
		}
		if (!passwordMatches) {
			throw new BadCredentialsException(INVALID_CREDENTIALS);
		}
		IdentityPrincipal authenticatedPrincipal = principal instanceof IdentityPrincipal identityPrincipal
				? identityPrincipal.withoutCredentials()
				: null;
		if (authenticatedPrincipal == null) {
			throw new BadCredentialsException(INVALID_CREDENTIALS);
		}
		return new UsernamePasswordAuthenticationToken(
				authenticatedPrincipal, null, authenticatedPrincipal.getAuthorities());
	}

	private static char[] credentials(Authentication authentication) {
		Object credentials = authentication.getCredentials();
		if (credentials instanceof char[] password) {
			return password;
		}
		throw new BadCredentialsException(INVALID_CREDENTIALS);
	}

	@Override
	public boolean supports(Class<?> authentication) {
		return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
	}
}
