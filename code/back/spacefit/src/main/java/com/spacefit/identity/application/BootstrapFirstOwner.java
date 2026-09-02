package com.spacefit.identity.application;

import com.spacefit.identity.application.model.OwnerBootstrapCommand;
import com.spacefit.identity.application.model.OwnerBootstrapResult;
import com.spacefit.identity.application.port.PasswordHashingPort;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.application.port.UuidGenerator;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public final class BootstrapFirstOwner {

	private final UserRepository users;
	private final RoleRepository roles;
	private final PasswordHashingPort passwordHashing;
	private final AuditApplicationService audit;
	private final UuidGenerator uuidGenerator;
	private final Clock clock;

	public BootstrapFirstOwner(UserRepository users, RoleRepository roles, PasswordHashingPort passwordHashing,
			AuditApplicationService audit, UuidGenerator uuidGenerator, Clock clock) {
		this.users = users;
		this.roles = roles;
		this.passwordHashing = passwordHashing;
		this.audit = audit;
		this.uuidGenerator = uuidGenerator;
		this.clock = clock;
	}

	@Transactional
	public OwnerBootstrapResult bootstrap(OwnerBootstrapCommand command) {
		if (!command.enabled()) {
			return new OwnerBootstrapResult(OwnerBootstrapResult.Status.DISABLED, null);
		}
		if (command.email() == null || command.email().isBlank() || command.password() == null
				|| command.correlationId() == null) {
			throw new BootstrapConfigurationException("Owner bootstrap requires email, password and correlation id");
		}
		if (users.existsActiveOwner()) {
			return new OwnerBootstrapResult(OwnerBootstrapResult.Status.ALREADY_EXISTS, null);
		}
		NormalizedEmail email = NormalizedEmail.of(command.email());
		if (users.findByEmail(email).isPresent()) {
			throw new EmailAlreadyRegisteredException();
		}
		Role ownerRole = roles.findByCode(RoleCode.OWNER)
				.orElseThrow(() -> new RoleNotFoundException(RoleCode.OWNER));
		ownerRole.requireActive();
		char[] rawPassword = command.password().copy();
		PasswordHash hash;
		try {
			hash = passwordHashing.encode(rawPassword);
		} finally {
			Arrays.fill(rawPassword, '\0');
			command.password().close();
		}
		UUID ownerId = uuidGenerator.generate();
		User owner = User.createManaged(ownerId, email, hash, Set.of(ownerRole), clock.instant());
		users.save(owner);
		audit.record(null, AuditAction.OWNER_BOOTSTRAPPED, "USER", ownerId.toString(), command.correlationId(),
				Map.of("ownerUserId", ownerId.toString()));
		return new OwnerBootstrapResult(OwnerBootstrapResult.Status.CREATED, ownerId);
	}
}
