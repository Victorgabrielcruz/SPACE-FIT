package com.spacefit.identity.application;

import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.model.UserAdminView;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.audit.AuditAction;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.User;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserManagementService {

	private final UserRepository users;
	private final RoleRepository roles;
	private final AuditApplicationService audit;
	private final SessionPort sessions;
	private final Clock clock;

	public UserManagementService(UserRepository users, RoleRepository roles,
			AuditApplicationService audit, SessionPort sessions, Clock clock) {
		this.users = users;
		this.roles = roles;
		this.audit = audit;
		this.sessions = sessions;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public PageResult<UserAdminView> list(Actor actor, UserSearchCriteria criteria, PageRequest pageRequest) {
		requireUserManage(actor);
		PageResult<User> result = users.search(criteria, pageRequest);
		return new PageResult<>(result.content().stream().map(UserAdminView::from).toList(),
				result.page(), result.size(), result.totalElements());
	}

	@Transactional(readOnly = true)
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public UserAdminView get(Actor actor, UUID userId) {
		requireUserManage(actor);
		return UserAdminView.from(findUser(userId));
	}

	@Transactional
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public UserAdminView updateStatus(Actor actor, UUID userId, boolean active, UUID correlationId) {
		requireUserManage(actor);
		User user = findUser(userId);
		boolean previousStatus = user.active();
		if (active) {
			user.activate(clock.instant());
		} else {
			user.deactivate(users.existsAnotherActiveOwner(userId), clock.instant());
		}
		users.save(user);
		if (previousStatus != active) {
			audit.record(actor.userId(), AuditAction.USER_STATUS_CHANGED, "USER", userId.toString(), correlationId,
					Map.of("previousStatus", Boolean.toString(previousStatus),
							"newStatus", Boolean.toString(active), "targetUserId", userId.toString()));
			if (!active) {
				sessions.invalidateAllForPrincipal(user.email().value());
			}
		}
		return UserAdminView.from(user);
	}

	@Transactional
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public UserAdminView replaceRoles(Actor actor, UUID userId, Set<RoleCode> requestedCodes, UUID correlationId) {
		requireUserManage(actor);
		if (requestedCodes == null || requestedCodes.isEmpty()) {
			throw new InvalidRoleSelectionException("At least one role is required");
		}
		User user = findUser(userId);
		Set<RoleCode> previousCodes = user.roles().stream().map(Role::code).collect(Collectors.toUnmodifiableSet());
		Set<Role> requestedRoles = roles.findAllByCode(Set.copyOf(requestedCodes));
		Set<RoleCode> foundCodes = requestedRoles.stream().map(Role::code).collect(Collectors.toUnmodifiableSet());
		requestedCodes.stream().filter(code -> !foundCodes.contains(code)).findFirst()
				.ifPresent(code -> { throw new RoleNotFoundException(code); });
		user.replaceRoles(requestedRoles, users.existsAnotherActiveOwner(userId), clock.instant());
		users.save(user);
		Set<RoleCode> newCodes = user.roles().stream().map(Role::code).collect(Collectors.toUnmodifiableSet());
		if (!previousCodes.equals(newCodes)) {
			audit.record(actor.userId(), AuditAction.USER_ROLE_CHANGED, "USER", userId.toString(), correlationId,
					Map.of("previousRoles", sortedCodes(previousCodes), "newRoles", sortedCodes(newCodes),
							"targetUserId", userId.toString()));
		}
		return UserAdminView.from(user);
	}

	private User findUser(UUID userId) {
		return users.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
	}

	private void requireUserManage(Actor actor) {
		ActorAuthorization.require(actor, PermissionCode.USER_MANAGE);
	}

	private String sortedCodes(Set<RoleCode> codes) {
		return codes.stream().map(Enum::name).sorted().collect(Collectors.joining(","));
	}
}
