package com.spacefit.identity.application;

import java.util.UUID;

/**
 * Exceção lançada quando um usuário identificado por um determinado id não é
 * encontrado no repositório de usuários, tipicamente durante operações
 * administrativas de gestão de usuário (consulta, alteração de status,
 * alteração de papéis).
 * <p>
 * Normalmente resulta em uma resposta HTTP 404 (Not Found).
 */
public final class UserNotFoundException extends IdentityApplicationException {

	/**
	 * Cria a exceção informando o id do usuário que não foi encontrado.
	 *
	 * @param userId identificador do usuário que não foi localizado
	 */
	public UserNotFoundException(UUID userId) {
		super("User not found: " + userId);
	}
}
