package com.spacefit.identity.application;

import com.spacefit.identity.domain.authorization.Actor;
import com.spacefit.identity.domain.authorization.PermissionCode;

/**
 * Classe utilitária interna responsável por centralizar as verificações de
 * autorização (RBAC) usadas pelos serviços de aplicação do módulo {@code identity}.
 * Não deve ser instanciada; expõe apenas métodos estáticos.
 */
final class ActorAuthorization {

	/**
	 * Construtor privado que impede a instanciação desta classe utilitária.
	 */
	private ActorAuthorization() {
	}

	/**
	 * Garante que o ator informado possua a permissão exigida antes de prosseguir
	 * com uma operação sensível.
	 *
	 * @param actor      o ator autenticado que está tentando executar a operação;
	 *                   pode ser {@code null} caso não haja autenticação
	 * @param permission a permissão necessária para executar a operação
	 * @throws ApplicationAccessDeniedException se {@code actor} for {@code null}
	 *                                           ou não possuir a permissão exigida
	 *                                           (normalmente resulta em HTTP 403 Forbidden)
	 */
	static void require(Actor actor, PermissionCode permission) {
		if (actor == null || !actor.hasPermission(permission)) {
			throw new ApplicationAccessDeniedException(permission);
		}
	}
}
