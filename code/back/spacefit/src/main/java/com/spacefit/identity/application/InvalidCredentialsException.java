package com.spacefit.identity.application;

/**
 * Exceção lançada quando o e-mail e/ou a senha informados durante o login não
 * correspondem a um usuário válido, ativo e não bloqueado.
 * <p>
 * Por motivos de segurança, a mensagem é deliberadamente genérica (não
 * distingue "usuário não existe" de "senha incorreta"), evitando enumeração
 * de contas válidas. Normalmente resulta em HTTP 401 (Unauthorized).
 */
public final class InvalidCredentialsException extends IdentityApplicationException {

	/**
	 * Cria a exceção com a mensagem genérica padrão de credenciais inválidas.
	 */
	public InvalidCredentialsException() {
		super("Invalid email or password");
	}
}
