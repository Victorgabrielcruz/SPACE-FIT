package com.spacefit.identity.domain.authorization;

import com.spacefit.identity.domain.IdentityDomainException;

/**
 * Exceção lançada quando uma operação tenta utilizar ou ativar um comportamento associado a uma
 * {@link Role} que está inativa (desativada) no sistema.
 *
 * <p>É lançada, por exemplo, por {@link Role#requireActive()} quando uma role desativada é
 * atribuída a um usuário, impedindo que roles inativas concedam acesso indevido.</p>
 */
public final class InactiveRoleException extends IdentityDomainException {

	/**
	 * Cria a exceção informando o código da role inativa que causou a falha.
	 *
	 * @param roleCode código da role que está inativa
	 */
	public InactiveRoleException(RoleCode roleCode) {
		super("Role is inactive: " + roleCode);
	}
}
