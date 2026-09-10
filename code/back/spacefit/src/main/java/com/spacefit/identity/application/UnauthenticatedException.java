package com.spacefit.identity.application;

/**
 * Exceção lançada quando uma operação exige um usuário autenticado, mas não
 * existe nenhuma sessão ativa no contexto atual da requisição.
 * <p>
 * Normalmente resulta em uma resposta HTTP 401 (Unauthorized).
 */
public final class UnauthenticatedException extends IdentityApplicationException {

	/**
	 * Cria a exceção com a mensagem padrão indicando que autenticação é
	 * necessária.
	 */
	public UnauthenticatedException() {
		super("Authentication is required");
	}
}
