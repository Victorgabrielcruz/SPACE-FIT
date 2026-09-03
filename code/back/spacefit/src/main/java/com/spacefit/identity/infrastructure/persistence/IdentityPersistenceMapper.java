package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.audit.AuditLog;
import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;

import java.util.LinkedHashSet;
import java.util.stream.Collectors;

final class IdentityPersistenceMapper {

	private IdentityPersistenceMapper() {
	}

	static User toDomain(UserEntity entity) {
		return User.restore(entity.id(), NormalizedEmail.of(entity.email()), new PasswordHash(entity.passwordHash()),
				entity.active(), entity.customerRegistrationStatus(), entity.customerId(),
				entity.failedLoginAttempts(), entity.lockedUntil(), entity.lastLoginAt(),
				entity.createdAt(), entity.updatedAt(), entity.version(),
				entity.roles().stream().map(IdentityPersistenceMapper::toDomain).collect(
						Collectors.toCollection(LinkedHashSet::new)));
	}

	static Role toDomain(RoleEntity entity) {
		return new Role(entity.id(), entity.code(), entity.description(), entity.active(),
				entity.permissions().stream().map(IdentityPersistenceMapper::toDomain).collect(
						Collectors.toCollection(LinkedHashSet::new)));
	}

	static Permission toDomain(PermissionEntity entity) {
		return new Permission(entity.id(), entity.code(), entity.description());
	}

	static AuditLog toDomain(AuditLogEntity entity) {
		return AuditLog.record(entity.id(), entity.userId(), entity.action(), entity.resourceType(),
				entity.resourceId(), entity.timestamp(), entity.correlationId(), entity.metadata());
	}
}
