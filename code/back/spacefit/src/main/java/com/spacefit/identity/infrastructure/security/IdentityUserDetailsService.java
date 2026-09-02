package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.DomainValidationException;
import com.spacefit.identity.domain.user.NormalizedEmail;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
final class IdentityUserDetailsService implements UserDetailsService {

	private static final String NOT_FOUND_MESSAGE = "Invalid credentials";

	private final UserRepository users;
	private final Clock clock;

	IdentityUserDetailsService(UserRepository users, Clock clock) {
		this.users = users;
		this.clock = clock;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		try {
			return users.findByEmail(NormalizedEmail.of(username))
					.map(user -> IdentityPrincipal.from(user, clock))
					.orElseThrow(() -> new UsernameNotFoundException(NOT_FOUND_MESSAGE));
		} catch (DomainValidationException exception) {
			throw new UsernameNotFoundException(NOT_FOUND_MESSAGE);
		}
	}
}
