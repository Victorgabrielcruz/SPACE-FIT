package com.spacefit.identity.application;

import com.spacefit.identity.application.model.CustomerRegistrationView;
import com.spacefit.identity.application.model.RegisterCustomerCommand;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.messaging.CustomerRegistrationRequestedPayload;
import com.spacefit.messaging.RegistrationMessageTypes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class RegisterCustomerAccount {

	private final UserRepository users;
	private final RoleRepository roles;
	private final PasswordHashingPort passwordHashing;
	private final BusinessMessagePublisher messages;
	private final UuidGenerator uuidGenerator;
	private final Clock clock;

	public RegisterCustomerAccount(UserRepository users, RoleRepository roles, PasswordHashingPort passwordHashing,
			BusinessMessagePublisher messages, UuidGenerator uuidGenerator, Clock clock) {
		this.users = users;
		this.roles = roles;
		this.passwordHashing = passwordHashing;
		this.messages = messages;
		this.uuidGenerator = uuidGenerator;
		this.clock = clock;
	}

	@Transactional
	public CustomerRegistrationView register(RegisterCustomerCommand command) {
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
		User user = User.registerCustomerPending(uuidGenerator.generate(), email, passwordHash, customerRole, now);
		users.save(user);
		messages.publish(RegistrationMessageTypes.CUSTOMER_REGISTRATION_REQUESTED,
				RegistrationMessageTypes.VERSION, command.correlationId(), user.id(),
				new CustomerRegistrationRequestedPayload(user.id(), command.fullName(), command.phone()));
		return new CustomerRegistrationView(user.id(), user.id(), null, user.customerRegistrationStatus());
	}

	@Transactional(readOnly = true)
	public CustomerRegistrationView status(UUID userId) {
		User user = users.findById(userId).orElseThrow(CustomerRegistrationNotFoundException::new);
		if (!user.hasRole(RoleCode.CUSTOMER)) {
			throw new CustomerRegistrationNotFoundException();
		}
		return new CustomerRegistrationView(user.id(), user.id(), user.customerId(),
				user.customerRegistrationStatus());
	}
}
