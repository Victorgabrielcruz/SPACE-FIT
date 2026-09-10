package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.UUID;

/**
 * Projeção representando o estado de uma sessão de autenticação, exposta
 * pela camada de aplicação a adaptadores externos (ex.: controllers web)
 * após login bem-sucedido ou ao consultar a sessão atual.
 *
 * @param userId        identificador do usuário autenticado
 * @param customerId    identificador do cliente (customer) associado ao
 *                      usuário, quando aplicável; pode ser {@code null}
 * @param roles         conjunto imutável dos papéis (roles) atribuídos ao usuário
 * @param permissions   conjunto imutável das permissões concedidas ao usuário
 *                      (derivadas de seus papéis)
 * @param authenticated indica se a sessão está autenticada
 */
public record AuthSessionView(UUID userId, UUID customerId, Set<RoleCode> roles,
		Set<PermissionCode> permissions, boolean authenticated) {

	/**
	 * Construtor compacto que garante a imutabilidade dos conjuntos de papéis e
	 * permissões, copiando-os defensivamente.
	 */
	public AuthSessionView {
		roles = Set.copyOf(roles);
		permissions = Set.copyOf(permissions);
	}
}
