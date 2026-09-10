package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.Role;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Projeção somente leitura de um papel (role) do sistema, usada para expor
 * papéis e suas permissões associadas através da camada de aplicação.
 *
 * @param code        código único identificando o papel
 * @param description descrição textual do papel
 * @param active      indica se o papel está ativo e pode ser atribuído a usuários
 * @param permissions conjunto de códigos de permissões concedidas por este papel
 */
public record RoleView(RoleCode code, String description, boolean active, Set<PermissionCode> permissions) {

	/**
	 * Cria uma projeção {@link RoleView} a partir de uma entidade de domínio {@link Role}.
	 *
	 * @param role entidade de domínio contendo os dados do papel
	 * @return a projeção correspondente, pronta para ser exposta pela camada de aplicação
	 */
	public static RoleView from(Role role) {
		return new RoleView(role.code(), role.description(), role.active(), role.permissions().stream()
				.map(permission -> permission.code()).collect(Collectors.toUnmodifiableSet()));
	}
}
