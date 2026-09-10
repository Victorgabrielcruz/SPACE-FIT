package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.domain.audit.AuditLog;
import com.spacefit.identity.domain.authorization.Permission;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.PasswordHash;
import com.spacefit.identity.domain.user.User;

import java.util.LinkedHashSet;
import java.util.stream.Collectors;

/**
 * Componente utilitário responsável por converter entidades de persistência JPA em agregados e
 * objetos de domínio do módulo Identity, e vice-versa quando necessário na direção inversa.
 *
 * <p>Concentra toda a lógica de tradução entre o modelo relacional (entidades anotadas com
 * {@code @Entity}, como {@link UserEntity}, {@link RoleEntity}, {@link PermissionEntity} e
 * {@link AuditLogEntity}) e o modelo de domínio rico ({@link User}, {@link Role},
 * {@link Permission}, {@link AuditLog}), mantendo o domínio livre de qualquer dependência de
 * frameworks de persistência. É uma classe utilitária final, não instanciável, cujos métodos são
 * usados pelos adaptadores de repositório ({@code *RepositoryAdapter}) desta camada de
 * infraestrutura.</p>
 */
final class IdentityPersistenceMapper {

	/**
	 * Construtor privado que impede a instanciação desta classe utilitária.
	 */
	private IdentityPersistenceMapper() {
	}

	/**
	 * Converte uma {@link UserEntity} persistida em um agregado de domínio {@link User},
	 * restaurando também suas roles associadas.
	 *
	 * @param entity entidade de usuário lida do banco de dados
	 * @return o agregado de domínio {@link User} reconstruído a partir da entidade
	 */
	static User toDomain(UserEntity entity) {
		return User.restore(entity.id(), NormalizedEmail.of(entity.email()), new PasswordHash(entity.passwordHash()),
				entity.active(), entity.customerRegistrationStatus(), entity.customerId(),
				entity.failedLoginAttempts(), entity.lockedUntil(), entity.lastLoginAt(),
				entity.createdAt(), entity.updatedAt(), entity.version(),
				entity.roles().stream().map(IdentityPersistenceMapper::toDomain).collect(
						Collectors.toCollection(LinkedHashSet::new)));
	}

	/**
	 * Converte uma {@link RoleEntity} persistida em um objeto de domínio {@link Role},
	 * restaurando também suas permissões associadas.
	 *
	 * @param entity entidade de role lida do banco de dados
	 * @return o objeto de domínio {@link Role} reconstruído a partir da entidade
	 */
	static Role toDomain(RoleEntity entity) {
		return new Role(entity.id(), entity.code(), entity.description(), entity.active(),
				entity.permissions().stream().map(IdentityPersistenceMapper::toDomain).collect(
						Collectors.toCollection(LinkedHashSet::new)));
	}

	/**
	 * Converte uma {@link PermissionEntity} persistida em um objeto de domínio
	 * {@link Permission}.
	 *
	 * @param entity entidade de permissão lida do banco de dados
	 * @return o objeto de domínio {@link Permission} reconstruído a partir da entidade
	 */
	static Permission toDomain(PermissionEntity entity) {
		return new Permission(entity.id(), entity.code(), entity.description());
	}

	/**
	 * Converte uma {@link AuditLogEntity} persistida em um agregado de domínio {@link AuditLog}.
	 *
	 * @param entity entidade de log de auditoria lida do banco de dados
	 * @return o agregado de domínio {@link AuditLog} reconstruído a partir da entidade
	 */
	static AuditLog toDomain(AuditLogEntity entity) {
		return AuditLog.record(entity.id(), entity.userId(), entity.action(), entity.resourceType(),
				entity.resourceId(), entity.timestamp(), entity.correlationId(), entity.metadata());
	}
}
