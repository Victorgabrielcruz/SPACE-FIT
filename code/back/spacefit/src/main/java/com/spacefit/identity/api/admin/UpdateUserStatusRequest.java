package com.spacefit.identity.api.admin;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotNull;

/**
 * DTO de requisição usado para atualizar o status de atividade (ativo/inativo) de um usuário.
 *
 * @param active novo status desejado para a conta do usuário: {@code true} para ativar,
 *               {@code false} para desativar; obrigatório
 */
public record UpdateUserStatusRequest(@NotNull Boolean active) {

	/**
	 * Rejeita qualquer campo desconhecido presente no corpo JSON da requisição, garantindo que o
	 * payload contenha apenas o campo {@code active} esperado.
	 *
	 * @param field nome do campo desconhecido recebido no JSON
	 * @param value valor associado ao campo desconhecido
	 * @throws IllegalArgumentException sempre que um campo não mapeado é encontrado no payload
	 */
	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown status field: " + field);
	}
}
