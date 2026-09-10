package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.IdentityDomainException;

import java.time.Instant;

/**
 * Exceção lançada quando um usuário tenta realizar login (ou uma ação que exige autenticação)
 * enquanto sua conta está temporariamente bloqueada por excesso de tentativas de login inválidas.
 *
 * <p>É lançada por {@link User#recordLoginFailure} e {@link User#recordLoginSuccess} quando
 * {@link User#isLockedAt(Instant)} indica que o bloqueio ainda está vigente no momento informado.</p>
 */
public final class UserLockedException extends IdentityDomainException {

	/**
	 * Cria a exceção informando até quando a conta do usuário permanece bloqueada.
	 *
	 * @param lockedUntil instante até o qual o usuário permanece bloqueado
	 */
	public UserLockedException(Instant lockedUntil) {
		super("User is locked until " + lockedUntil);
	}
}
