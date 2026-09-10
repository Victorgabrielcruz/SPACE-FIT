package com.spacefit.identity.application;

/**
 * Exceção lançada quando se tenta registrar um novo usuário (owner ou
 * customer) utilizando um e-mail que já está cadastrado no sistema.
 * <p>
 * Normalmente resulta em uma resposta HTTP 409 (Conflict) na camada web, pois
 * representa um conflito com o estado atual do recurso.
 */
public final class EmailAlreadyRegisteredException extends IdentityApplicationException {

	/**
	 * Cria a exceção com a mensagem padrão indicando que o e-mail já está
	 * cadastrado.
	 */
	public EmailAlreadyRegisteredException() {
		super("Email is already registered");
	}
}
