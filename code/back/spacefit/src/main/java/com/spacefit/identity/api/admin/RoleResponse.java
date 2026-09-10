package com.spacefit.identity.api.admin;

import com.spacefit.identity.application.model.RoleView;
import com.spacefit.identity.domain.authorization.RoleCode;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * DTO de resposta que representa uma role (papel) do sistema de autorização, incluindo suas
 * permissões associadas.
 *
 * @param code código único da role (ex.: {@code ADMIN}, {@code CUSTOMER})
 * @param description descrição textual da finalidade da role
 * @param active indica se a role está ativa e pode ser atribuída a novos usuários
 * @param permissions conjunto de permissões concedidas por esta role (imutável)
 */
public record RoleResponse(RoleCode code, String description, boolean active, Set<PermissionResponse> permissions) {

	/**
	 * Construtor compacto que garante a imutabilidade do conjunto de permissões.
	 */
	public RoleResponse {
		permissions = Set.copyOf(permissions);
	}

	/**
	 * Converte uma visão de aplicação {@link RoleView} para o DTO de resposta da API.
	 *
	 * @param view visão de aplicação contendo os dados da role
	 * @return novo {@link RoleResponse} com os dados copiados de {@code view}
	 */
	public static RoleResponse from(RoleView view) {
		return new RoleResponse(view.code(), view.description(), view.active(), view.permissions().stream()
				.map(PermissionResponse::new).collect(Collectors.toUnmodifiableSet()));
	}
}
