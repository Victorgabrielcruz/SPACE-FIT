package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entidade de domínio que representa um papel (role) atribuível a usuários, agregando um
 * conjunto de {@link Permission permissões}.
 *
 * <p>Uma {@code Role} pode estar ativa ou inativa. Roles marcadas como
 * {@link RoleCode#isReservedForFutureUse() reservadas para uso futuro} (como
 * {@code EMPLOYEE} e {@code MANAGER}) não podem ser ativadas nesta versão (MVP) do sistema — essa
 * regra é validada já no construtor. A igualdade entre instâncias é definida exclusivamente pelo
 * {@link #code()}.</p>
 */
public final class Role {

	private static final int MAX_DESCRIPTION_LENGTH = 255;

	private final UUID id;
	private final RoleCode code;
	private final String description;
	private final boolean active;
	private final Set<Permission> permissions;

	/**
	 * Cria uma role validando seus dados e a regra de roles reservadas.
	 *
	 * @param id identificador único da role; obrigatório
	 * @param code código único da role; obrigatório
	 * @param description descrição legível da role; obrigatória e limitada a
	 *        {@value #MAX_DESCRIPTION_LENGTH} caracteres
	 * @param active se {@code true}, indica que a role está ativa e pode ser utilizada
	 * @param permissions conjunto de permissões concedidas por esta role; não pode ser {@code null}
	 *        nem conter elementos nulos
	 * @throws DomainValidationException se a descrição for inválida, se {@code permissions} for
	 *         inválido, ou se tentar ativar ({@code active == true}) uma role cujo {@code code}
	 *         seja {@link RoleCode#isReservedForFutureUse() reservado para uso futuro}
	 */
	public Role(UUID id, RoleCode code, String description, boolean active, Set<Permission> permissions) {
		this.id = Objects.requireNonNull(id, "Role id is required");
		this.code = Objects.requireNonNull(code, "Role code is required");
		this.description = normalizeDescription(description);
		this.active = active;
		this.permissions = immutablePermissions(permissions);
		if (active && code.isReservedForFutureUse()) {
			throw new DomainValidationException("Reserved role cannot be activated in the MVP: " + code);
		}
	}

	/**
	 * Normaliza e valida a descrição da role.
	 *
	 * @param description descrição bruta informada
	 * @return a descrição normalizada (sem espaços nas extremidades)
	 * @throws DomainValidationException se a descrição for nula, em branco ou exceder o tamanho
	 *         máximo permitido
	 */
	private static String normalizeDescription(String description) {
		if (description == null || description.isBlank()) {
			throw new DomainValidationException("Role description is required");
		}
		String normalized = description.trim();
		if (normalized.length() > MAX_DESCRIPTION_LENGTH) {
			throw new DomainValidationException("Role description exceeds 255 characters");
		}
		return normalized;
	}

	/**
	 * Valida e cria uma cópia imutável do conjunto de permissões da role.
	 *
	 * @param permissions conjunto bruto de permissões informado
	 * @return cópia imutável do conjunto de permissões, preservando a ordem de inserção
	 * @throws DomainValidationException se {@code permissions} for {@code null} ou contiver
	 *         elementos nulos
	 */
	private static Set<Permission> immutablePermissions(Set<Permission> permissions) {
		if (permissions == null) {
			throw new DomainValidationException("Role permissions are required");
		}
		if (permissions.stream().anyMatch(Objects::isNull)) {
			throw new DomainValidationException("Role permissions cannot contain null");
		}
		return Collections.unmodifiableSet(new LinkedHashSet<>(permissions));
	}

	/**
	 * Garante que esta role está ativa, lançando exceção caso contrário.
	 *
	 * <p>Usado como guarda de invariante sempre que uma role inativa não pode ser utilizada
	 * (por exemplo, ao atribuir roles a um {@code User}).</p>
	 *
	 * @throws InactiveRoleException se esta role estiver inativa
	 */
	public void requireActive() {
		if (!active) {
			throw new InactiveRoleException(code);
		}
	}

	/**
	 * Verifica se esta role, estando ativa, concede a permissão informada.
	 *
	 * @param permissionCode código da permissão a verificar
	 * @return {@code true} se a role estiver ativa e possuir a permissão informada;
	 *         {@code false} caso contrário (inclusive se a role estiver inativa)
	 */
	public boolean grants(PermissionCode permissionCode) {
		return active && permissions.stream().anyMatch(permission -> permission.code() == permissionCode);
	}

	/** @return o identificador único desta role */
	public UUID id() {
		return id;
	}

	/** @return o código único que identifica esta role */
	public RoleCode code() {
		return code;
	}

	/** @return a descrição legível desta role */
	public String description() {
		return description;
	}

	/** @return {@code true} se esta role estiver ativa e disponível para uso */
	public boolean active() {
		return active;
	}

	/** @return o conjunto imutável de permissões concedidas por esta role */
	public Set<Permission> permissions() {
		return permissions;
	}

	/**
	 * Duas roles são consideradas iguais quando possuem o mesmo {@link #code()}.
	 *
	 * @param other objeto a ser comparado
	 * @return {@code true} se {@code other} for uma {@link Role} com o mesmo código
	 */
	@Override
	public boolean equals(Object other) {
		return this == other || other instanceof Role role && code == role.code;
	}

	/**
	 * @return o hash code baseado exclusivamente no {@link #code()}, consistente com {@link #equals(Object)}
	 */
	@Override
	public int hashCode() {
		return code.hashCode();
	}
}
