package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.IdentityDomainException;

/**
 * Exceção lançada quando uma exceção que requer um usuário ativo (login, alteração de senha
 * etc.) é executada em um usuário desativado.
 *
 * <p>É lançada, por exemplo, por {@link User#recordLoginFailure} e {@link User#recordLoginSuccess}
 * quando o usuário está inativo, impedindo qualquer tentativa de autenticação (bem ou
 * malsucedida) contra uma conta desativada.</p>
 */
public final class UserInactiveException extends IdentityDomainException {

	/**
	 * Cria a exceção com a mensagem padrão indicando que o usuário está inativo.
	 */
	public UserInactiveException() {
		super("User is inactive");
	}
}
