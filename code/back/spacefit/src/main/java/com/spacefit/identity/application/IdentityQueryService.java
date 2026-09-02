package com.spacefit.identity.application;

import com.spacefit.identity.IdentityQueryApi;
import com.spacefit.identity.IdentityUserStatus;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class IdentityQueryService implements IdentityQueryApi {

	private final UserRepository users;

	public IdentityQueryService(UserRepository users) {
		this.users = users;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<IdentityUserStatus> findUserStatus(UUID userId) {
		Objects.requireNonNull(userId, "User id is required");
		return users.findById(userId).map(user -> new IdentityUserStatus(
				user.id(), user.active(),
				user.roles().stream().map(Role::code).map(Enum::name).collect(Collectors.toUnmodifiableSet()),
				user.roles().stream().flatMap(role -> role.permissions().stream()).map(Permission::code)
						.map(Enum::name).collect(Collectors.toUnmodifiableSet())));
	}
}
