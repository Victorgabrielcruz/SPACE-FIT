package com.spacefit.identity.api.auth;

import com.spacefit.identity.application.model.AuthSessionView;
import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.UUID;

/**
 * DTO de resposta que representa o estado da sessão de autenticação atual do usuário, incluindo
 * suas roles e permissões efetivas.
 *
 * @param userId identificador do usuário autenticado, ou {@code null} caso a sessão não esteja
 *               autenticada
 * @param customerId identificador do cliente associado ao usuário, ou {@code null} caso não
 *                   aplicável ou a sessão não esteja autenticada
 * @param roles conjunto de códigos de role atribuídos ao usuário autenticado (imutável)
 * @param permissions conjunto de códigos de permissão efetivamente concedidos ao usuário
 *                    autenticado (imutável)
 * @param authenticated indica se a sessão atual representa um usuário autenticado ({@code true})
 *                      ou uma sessão anônima ({@code false})
 */
public record AuthSessionResponse(UUID userId, UUID customerId, Set<RoleCode> roles,
		Set<PermissionCode> permissions, boolean authenticated) {

	/**
	 * Construtor compacto que garante a imutabilidade dos conjuntos de roles e permissões.
	 */
	public AuthSessionResponse {
		roles = Set.copyOf(roles);
		permissions = Set.copyOf(permissions);
	}

	/**
	 * Converte uma visão de aplicação {@link AuthSessionView} para o DTO de resposta da API.
	 *
	 * @param view visão de aplicação contendo os dados da sessão autenticada
	 * @return novo {@link AuthSessionResponse} com os dados copiados de {@code view}
	 */
	public static AuthSessionResponse from(AuthSessionView view) {
		return new AuthSessionResponse(view.userId(), view.customerId(), view.roles(), view.permissions(),
				view.authenticated());
	}
}
