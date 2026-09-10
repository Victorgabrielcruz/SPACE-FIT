package com.spacefit.identity.api.admin;

import com.spacefit.identity.application.model.UserAdminView;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * DTO de resposta que representa a visão administrativa completa de um usuário, incluindo suas
 * roles, permissões efetivas e informações de auditoria (datas de login, criação e atualização).
 *
 * @param id identificador único do usuário
 * @param email endereço de e-mail do usuário
 * @param active indica se a conta do usuário está ativa
 * @param roles conjunto de códigos de role atribuídos ao usuário (imutável)
 * @param permissions conjunto de códigos de permissão efetivamente concedidos ao usuário,
 *                    derivados das roles atribuídas (imutável)
 * @param lastLoginAt instante do último login realizado pelo usuário, ou {@code null} caso nunca
 *                    tenha efetuado login
 * @param createdAt instante de criação do registro do usuário
 * @param updatedAt instante da última atualização do registro do usuário
 * @param version número de versão usado para controle de concorrência otimista
 */
public record UserAdminResponse(UUID id, String email, boolean active, Set<RoleCode> roles,
		Set<PermissionCode> permissions, Instant lastLoginAt, Instant createdAt, Instant updatedAt, long version) {

	/**
	 * Construtor compacto que garante a imutabilidade dos conjuntos de roles e permissões.
	 */
	public UserAdminResponse {
		roles = Set.copyOf(roles);
		permissions = Set.copyOf(permissions);
	}

	/**
	 * Converte uma visão de aplicação {@link UserAdminView} para o DTO de resposta da API.
	 *
	 * @param view visão de aplicação contendo os dados administrativos do usuário
	 * @return novo {@link UserAdminResponse} com os dados copiados de {@code view}
	 */
	public static UserAdminResponse from(UserAdminView view) {
		return new UserAdminResponse(view.id(), view.email(), view.active(), view.roles(), view.permissions(),
				view.lastLoginAt(), view.createdAt(), view.updatedAt(), view.version());
	}
}
