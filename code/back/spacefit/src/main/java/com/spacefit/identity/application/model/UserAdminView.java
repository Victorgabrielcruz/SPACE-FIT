package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.User;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Projeção administrativa somente leitura de um usuário, utilizada por
 * interfaces de gestão de usuários (ex.: painel administrativo) para exibir
 * seus dados, papéis, permissões e metadados de auditoria/controle de
 * concorrência.
 *
 * @param id          identificador único do usuário
 * @param email       endereço de e-mail do usuário
 * @param active      indica se a conta do usuário está ativa
 * @param roles       conjunto de códigos dos papéis atribuídos ao usuário
 * @param permissions conjunto de códigos das permissões efetivamente
 *                    concedidas ao usuário (derivadas de seus papéis)
 * @param lastLoginAt instante do último login bem-sucedido; pode ser {@code null}
 * @param createdAt   instante de criação do usuário
 * @param updatedAt   instante da última atualização do usuário
 * @param version     número de versão usado para controle de concorrência otimista
 */
public record UserAdminView(UUID id, String email, boolean active, Set<RoleCode> roles,
		Set<PermissionCode> permissions, Instant lastLoginAt, Instant createdAt, Instant updatedAt, long version) {

	/**
	 * Cria uma projeção {@link UserAdminView} a partir de uma entidade de
	 * domínio {@link User}, calculando o conjunto efetivo de permissões
	 * concedidas com base nos papéis do usuário.
	 *
	 * @param user entidade de domínio contendo os dados do usuário
	 * @return a projeção correspondente, pronta para ser exposta pela camada de aplicação
	 */
	public static UserAdminView from(User user) {
		Set<RoleCode> roles = user.roles().stream().map(role -> role.code()).collect(Collectors.toUnmodifiableSet());
		Set<PermissionCode> permissions = user.roles().stream()
				.flatMap(role -> role.permissions().stream())
				.filter(permission -> user.hasPermission(permission.code()))
				.map(permission -> permission.code())
				.collect(Collectors.toUnmodifiableSet());
		return new UserAdminView(user.id(), user.email().value(), user.active(), roles, permissions,
				user.lastLoginAt(), user.createdAt(), user.updatedAt(), user.version());
	}
}
