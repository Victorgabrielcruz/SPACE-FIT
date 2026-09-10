package com.spacefit.identity.application;

/**
 * Superclasse abstrata de todas as exceções de aplicação do módulo
 * {@code identity}. Serve como ponto único de captura para os adaptadores de
 * entrada (web, mensageria, etc.) mapearem falhas de caso de uso para
 * respostas apropriadas (códigos HTTP, mensagens de erro, etc.).
 */
public abstract class IdentityApplicationException extends RuntimeException {

	/**
	 * Cria a exceção com a mensagem descritiva do erro de aplicação.
	 *
	 * @param message mensagem detalhando a causa do erro, destinada a logs e/ou
	 *                respostas de erro
	 */
	protected IdentityApplicationException(String message) {
		super(message);
	}
}
