package com.spacefit.identity.application;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.CustomerAccountPort;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public final class RegisterCustomerAccount {

	private final UserRepository users;
	private final RoleRepository roles;
	private final PasswordHashingPort passwordHashing;
	private final CustomerAccountPort customers;
	private final SessionPort sessions;
	private final UuidGenerator uuidGenerator;
	private final Clock clock;

	public RegisterCustomerAccount(UserRepository users, RoleRepository roles, PasswordHashingPort passwordHashing,
			CustomerAccountPort customers, SessionPort sessions, UuidGenerator uuidGenerator, Clock clock) {
		this.users = users;
		this.roles = roles;
		this.passwordHashing = passwordHashing;
		this.customers = customers;
		this.sessions = sessions;
		this.uuidGenerator = uuidGenerator;
		this.clock = clock;
	}

	@Transactional
	public AuthSessionView register(RegisterCustomerCommand command) {
		NormalizedEmail email = NormalizedEmail.of(command.email());
		if (users.findByEmail(email).isPresent()) {
			throw new EmailAlreadyRegisteredException();
		}
		Role customerRole = roles.findByCode(RoleCode.CUSTOMER)
				.orElseThrow(() -> new RoleNotFoundException(RoleCode.CUSTOMER));
		customerRole.requireActive();
		char[] rawPassword = command.password().copy();
		PasswordHash passwordHash;
		try {
			passwordHash = passwordHashing.encode(rawPassword);
		} finally {
			java.util.Arrays.fill(rawPassword, '\0');
			command.password().close();
		}
		Instant now = clock.instant();
		User user = User.registerCustomer(uuidGenerator.generate(), email, passwordHash, customerRole, now);
		users.save(user);
		UUID customerId = customers.createForUser(user.id(), command.fullName(), command.phone(), command.correlationId());
		return sessions.establishOrRotate(user, customerId);
	}
}
