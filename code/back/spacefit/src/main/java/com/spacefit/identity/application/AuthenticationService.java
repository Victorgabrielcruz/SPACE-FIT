package com.spacefit.identity.application;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.application.model.LoginCommand;
import com.spacefit.identity.application.port.AuthenticationPort;
import com.spacefit.identity.application.port.CustomerAccountPort;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

@Service
public final class AuthenticationService {

	private final UserRepository users;
	private final AuthenticationPort authentication;
	private final SessionPort sessions;
	private final CustomerAccountPort customers;
	private final Clock clock;
	private final int maximumAttempts;
	private final Duration lockDuration;

	public AuthenticationService(UserRepository users, AuthenticationPort authentication, SessionPort sessions,
			CustomerAccountPort customers, Clock clock, int maximumAttempts, Duration lockDuration) {
		this.users = users;
		this.authentication = authentication;
		this.sessions = sessions;
		this.customers = customers;
		this.clock = clock;
		if (maximumAttempts < 1) {
			throw new IllegalArgumentException("Maximum login attempts must be positive");
		}
		if (lockDuration == null || lockDuration.isZero() || lockDuration.isNegative()) {
			throw new IllegalArgumentException("Lock duration must be positive");
		}
		this.maximumAttempts = maximumAttempts;
		this.lockDuration = lockDuration;
	}

	@Transactional(noRollbackFor = InvalidCredentialsException.class)
	public AuthSessionView login(LoginCommand command) {
		NormalizedEmail email = NormalizedEmail.of(command.email());
		Optional<User> possibleUser = users.findByEmail(email);
		char[] rawPassword = command.password().copy();
		boolean authenticated;
		try {
			authenticated = authentication.authenticate(email, rawPassword);
		} finally {
			Arrays.fill(rawPassword, '\0');
			command.password().close();
		}
		if (possibleUser.isEmpty()) {
			throw new InvalidCredentialsException();
		}
		User user = possibleUser.get();
		Instant now = clock.instant();
		if (!user.active()) {
			throw new InvalidCredentialsException();
		}
		if (user.isLockedAt(now)) {
			throw new InvalidCredentialsException();
		}
		if (!authenticated) {
			user.recordLoginFailure(now, maximumAttempts, lockDuration);
			users.save(user);
			throw new InvalidCredentialsException();
		}
		user.recordLoginSuccess(now);
		users.save(user);
		UUID customerId = customers.findCustomerIdByUserId(user.id()).orElse(null);
		return sessions.establishOrRotate(user, customerId);
	}

	public void logout() {
		sessions.invalidate();
	}

	public AuthSessionView getCurrentSession() {
		return sessions.current().orElseThrow(UnauthenticatedException::new);
	}
}
