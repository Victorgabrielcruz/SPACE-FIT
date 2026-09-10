package com.spacefit.identity.application;

/**
 * Exceção lançada quando a seleção de papéis (roles) informada para um
 * usuário é inválida, por exemplo ao tentar substituir os papéis de um
 * usuário sem informar nenhum papel, ou ao referenciar um conjunto vazio de
 * papéis.
 * <p>
 * Normalmente resulta em uma resposta HTTP 400 (Bad Request), pois indica uma
 * requisição malformada por parte do cliente.
 */
public final class InvalidRoleSelectionException extends IdentityApplicationException {

	/**
	 * Cria a exceção com a mensagem detalhando o motivo da seleção de papéis ser
	 * inválida.
	 *
	 * @param message descrição do problema com a seleção de papéis informada
	 */
	public InvalidRoleSelectionException(String message) {
		super(message);
	}
}
