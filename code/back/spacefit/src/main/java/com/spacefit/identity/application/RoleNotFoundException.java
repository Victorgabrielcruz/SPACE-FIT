package com.spacefit.identity.application;

import com.spacefit.identity.domain.authorization.RoleCode;

/**
 * Exceção lançada quando um papel (role) esperado, identificado pelo seu
 * código, não é encontrado no repositório de papéis. Normalmente indica um
 * problema de dados de referência (seed) ausentes, como o papel OWNER ou
 * CUSTOMER não terem sido cadastrados.
 * <p>
 * Costuma resultar em uma resposta HTTP 500 (Internal Server Error), pois
 * representa uma inconsistência de configuração/dados do sistema, não um
 * erro do cliente da API.
 */
public final class RoleNotFoundException extends IdentityApplicationException {

	/**
	 * Cria a exceção informando o código do papel que não foi encontrado.
	 *
	 * @param roleCode código do papel que não foi localizado no repositório
	 */
	public RoleNotFoundException(RoleCode roleCode) {
		super("Role not found: " + roleCode);
	}
}
