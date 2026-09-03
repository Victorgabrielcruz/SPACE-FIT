package com.spacefit.identity.application;

import com.spacefit.identity.application.model.AuditSearchCriteria;
import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.application.port.AuditLogRepository;
import com.spacefit.identity.application.port.RoleRepository;
import com.spacefit.identity.application.port.SessionPort;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.audit.AuditLog;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.ActorType;
import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.User;
import com.spacefit.messaging.BusinessMessagePublisher;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

final class ApplicationTestFixtures {

	private ApplicationTestFixtures() {
	}

	static Role role(RoleCode code, PermissionCode... permissionCodes) {
		Set<Permission> permissions = java.util.Arrays.stream(permissionCodes)
				.map(permission -> new Permission(UUID.randomUUID(), permission, permission.name()))
				.collect(Collectors.toUnmodifiableSet());
		return new Role(UUID.randomUUID(), code, code.name(), true, permissions);
	}

	static Actor actor(PermissionCode... permissions) {
		return new Actor(UUID.randomUUID(), ActorType.USER, Set.of(permissions));
	}

	static final class Users implements UserRepository {
		private final Map<UUID, User> values = new LinkedHashMap<>();

		@Override
		public Optional<User> findByEmail(NormalizedEmail email) {
			return values.values().stream().filter(user -> user.email().equals(email)).findFirst();
		}

		@Override
		public Optional<User> findById(UUID userId) {
			return Optional.ofNullable(values.get(userId));
		}

		@Override
		public User save(User user) {
			values.put(user.id(), user);
			return user;
		}

		@Override
		public PageResult<User> search(UserSearchCriteria criteria, PageRequest pageRequest) {
			List<User> filtered = values.values().stream()
					.filter(user -> criteria.email() == null || user.email().value().contains(criteria.email()))
					.filter(user -> criteria.active() == null || user.active() == criteria.active())
					.filter(user -> criteria.role() == null || user.hasRole(criteria.role()))
					.sorted(Comparator.comparing(user -> user.email().value())).toList();
			int from = Math.min(pageRequest.page() * pageRequest.size(), filtered.size());
			int to = Math.min(from + pageRequest.size(), filtered.size());
			return new PageResult<>(filtered.subList(from, to), pageRequest.page(), pageRequest.size(), filtered.size());
		}

		@Override
		public boolean existsActiveOwner() {
			return values.values().stream().anyMatch(user -> user.active() && user.hasRole(RoleCode.OWNER));
		}

		@Override
		public boolean existsAnotherActiveOwner(UUID excludedUserId) {
			return values.values().stream().anyMatch(user -> !user.id().equals(excludedUserId)
					&& user.active() && user.hasRole(RoleCode.OWNER));
		}

		Collection<User> all() {
			return values.values();
		}
	}

	static final class Roles implements RoleRepository {
		private final Map<RoleCode, Role> values = new EnumMap<>(RoleCode.class);

		Roles(Role... roles) {
			for (Role role : roles) values.put(role.code(), role);
		}

		@Override
		public Optional<Role> findByCode(RoleCode code) {
			return Optional.ofNullable(values.get(code));
		}

		@Override
		public List<Role> findAll() {
			return List.copyOf(values.values());
		}

		@Override
		public Set<Role> findAllByCode(Set<RoleCode> codes) {
			return codes.stream().map(values::get).filter(java.util.Objects::nonNull).collect(Collectors.toUnmodifiableSet());
		}
	}

	static final class Audits implements AuditLogRepository {
		private final List<AuditLog> values = new ArrayList<>();

		@Override
		public AuditLog save(AuditLog auditLog) {
			values.add(auditLog);
			return auditLog;
		}

		@Override
		public PageResult<AuditLog> search(AuditSearchCriteria criteria, PageRequest pageRequest) {
			List<AuditLog> filtered = values.stream()
					.filter(log -> criteria.userId() == null || java.util.Objects.equals(log.userId(), criteria.userId()))
					.filter(log -> criteria.action() == null || log.action() == criteria.action()).toList();
			return new PageResult<>(filtered, pageRequest.page(), pageRequest.size(), filtered.size());
		}

		List<AuditLog> all() { return List.copyOf(values); }
	}

	static final class Sessions implements SessionPort {
		private AuthSessionView current;
		private int rotations;
		private final List<String> invalidatedPrincipals = new ArrayList<>();

		@Override
		public AuthSessionView establishOrRotate(User user, UUID customerId) {
			Set<RoleCode> roles = user.roles().stream().map(Role::code).collect(Collectors.toUnmodifiableSet());
			Set<PermissionCode> permissions = user.roles().stream().flatMap(role -> role.permissions().stream())
					.map(Permission::code).collect(Collectors.toUnmodifiableSet());
			current = new AuthSessionView(user.id(), customerId, roles, permissions, true);
			rotations++;
			return current;
		}

		@Override public Optional<AuthSessionView> current() { return Optional.ofNullable(current); }
		@Override public void invalidate() { current = null; }
		@Override public void invalidateAllForPrincipal(String principalName) {
			invalidatedPrincipals.add(principalName);
			current = null;
		}
		int rotations() { return rotations; }
		List<String> invalidatedPrincipals() { return List.copyOf(invalidatedPrincipals); }
	}

	static final class Messages implements BusinessMessagePublisher {
		private int publications;
		private String lastEventType;

		@Override
		public UUID publish(String eventType, int version, UUID correlationId, UUID aggregateId, Object payload) {
			publications++;
			lastEventType = eventType;
			return UUID.randomUUID();
		}

		@Override
		public UUID publish(UUID eventId, String eventType, int version, Instant occurredAt,
				UUID correlationId, UUID aggregateId, Object payload) {
			publications++;
			lastEventType = eventType;
			return eventId;
		}

		int publications() { return publications; }
		String lastEventType() { return lastEventType; }
	}
}
