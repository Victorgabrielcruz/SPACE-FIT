package com.spacefit.identity.api.common;

import com.spacefit.identity.application.UnauthenticatedException;
import com.spacefit.identity.application.model.AuthenticatedIdentity;
import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.ActorType;

/**
 * Fábrica utilitária responsável por converter uma {@link AuthenticatedIdentity} (identidade
 * autenticada extraída do contexto de segurança do Spring) em um {@link Actor} de domínio, usado
 * pelos serviços de aplicação para executar verificações de autorização.
 *
 * <p>Classe final e não instanciável, contendo apenas métodos estáticos utilitários.</p>
 */
public final class AuthenticatedActorFactory {

	private AuthenticatedActorFactory() {
	}

	/**
	 * Converte a identidade autenticada do usuário em um {@link Actor} de domínio.
	 *
	 * @param identity identidade autenticada extraída do contexto de segurança, ou {@code null}
	 *                 caso não exista usuário autenticado
	 * @return novo {@link Actor} representando o usuário autenticado, com seu identificador,
	 *         tipo {@link ActorType#USER} e permissões associadas
	 * @throws UnauthenticatedException caso {@code identity} seja {@code null}, indicando que a
	 *                                  operação exige um usuário autenticado
	 */
	public static Actor from(AuthenticatedIdentity identity) {
		if (identity == null) {
			throw new UnauthenticatedException();
		}
		return new Actor(identity.userId(), ActorType.USER, identity.permissions());
	}
}
