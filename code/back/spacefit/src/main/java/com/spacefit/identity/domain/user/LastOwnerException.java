package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.IdentityDomainException;

/**
 * Exceção lançada quando uma operação tentaria deixar o sistema sem nenhum usuário ativo com a
 * role {@code OWNER}.
 *
 * <p>É lançada por {@link User#deactivate(boolean, java.time.Instant)} ou
 * {@link User#replaceRoles(java.util.Set, boolean, java.time.Instant)} quando o usuário sendo
 * alterado é o último {@code OWNER} ativo e nenhum outro owner ativo existe no sistema, protegendo
 * a invariante de que sempre deve haver ao menos um proprietário ativo capaz de administrar o
 * sistema.</p>
 */
public final class LastOwnerException extends IdentityDomainException {

	/**
	 * Cria a exceção com a mensagem padrão explicando a violação da invariante do último owner.
	 */
	public LastOwnerException() {
		super("The last active owner cannot be deactivated or lose the OWNER role");
	}
}
