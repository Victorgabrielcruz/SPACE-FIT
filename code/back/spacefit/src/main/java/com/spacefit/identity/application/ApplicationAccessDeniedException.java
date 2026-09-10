package com.spacefit.identity.application;

import com.spacefit.identity.domain.authorization.PermissionCode;

/**
 * Exceção lançada quando um ator autenticado tenta executar uma operação para a
 * qual não possui a permissão necessária. É disparada tipicamente por
 * {@link ActorAuthorization#require(com.spacefit.identity.domain.authorization.Actor, PermissionCode)}
 * a partir dos serviços de aplicação (ex.: {@link AuditApplicationService},
 * {@link UserManagementService}, {@link RoleQueryService}).
 * <p>
 * Normalmente é traduzida pela camada de adaptação web em uma resposta
 * HTTP 403 (Forbidden), pois o usuário está autenticado mas não autorizado.
 */
public final class ApplicationAccessDeniedException extends IdentityApplicationException {

	/**
	 * Cria a exceção informando qual permissão estava ausente no ator.
	 *
	 * @param permission o código da permissão que o ator não possuía e que era
	 *                   necessária para completar a operação
	 */
	public ApplicationAccessDeniedException(PermissionCode permission) {
		super("Required permission is missing: " + permission);
	}
}
