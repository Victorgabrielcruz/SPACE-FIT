package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.authorization.PermissionCode;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.UUID;

/**
 * Safe identity projection shared with inbound adapters. It deliberately omits
 * credentials, session identifiers and internal login counters.
 */
public interface AuthenticatedIdentity {

	/**
	 * @return o identificador único do usuário autenticado
	 */
	UUID userId();

	/**
	 * @return o conjunto de papéis (roles) atribuídos ao usuário autenticado
	 */
	Set<RoleCode> roles();

	/**
	 * @return o conjunto de permissões concedidas ao usuário autenticado
	 *         (derivadas de seus papéis)
	 */
	Set<PermissionCode> permissions();
}
