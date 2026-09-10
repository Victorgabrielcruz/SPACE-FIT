package com.spacefit.identity.api.admin;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.spacefit.identity.domain.authorization.RoleCode;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

/**
 * DTO de requisição usado para substituir integralmente o conjunto de roles atribuídas a um
 * usuário administrado.
 *
 * @param roles conjunto não vazio de códigos de role a serem atribuídos ao usuário; não pode
 *              conter elementos nulos
 */
public record ReplaceUserRolesRequest(@NotEmpty Set<@NotNull RoleCode> roles) {

	/**
	 * Construtor compacto que garante a imutabilidade do conjunto de roles informado.
	 */
	public ReplaceUserRolesRequest {
		roles = roles == null ? null : Set.copyOf(roles);
	}

	/**
	 * Rejeita qualquer campo desconhecido presente no corpo JSON da requisição, garantindo que o
	 * payload contenha apenas o campo {@code roles} esperado.
	 *
	 * @param field nome do campo desconhecido recebido no JSON
	 * @param value valor associado ao campo desconhecido
	 * @throws IllegalArgumentException sempre que um campo não mapeado é encontrado no payload
	 */
	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown role assignment field: " + field);
	}
}
