package com.spacefit.identity.api.auth;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de requisição usado para autenticar um usuário via e-mail e senha.
 *
 * <p>O método {@link #toString()} é sobrescrito para evitar o vazamento de credenciais em logs.</p>
 *
 * @param email endereço de e-mail do usuário, obrigatório, válido e com no máximo 320 caracteres
 * @param password senha em texto puro do usuário, obrigatória e com tamanho entre 12 e 64
 *                 caracteres
 */
public record LoginRequest(
		@NotBlank @Email @Size(max = 320) String email,
		@NotBlank @Size(min = 12, max = 64) String password) {

	/**
	 * Retorna uma representação textual segura da requisição, ocultando o e-mail e a senha para
	 * evitar exposição de dados sensíveis em logs.
	 *
	 * @return representação textual sem dados sensíveis
	 */
	@Override
	public String toString() {
		return "LoginRequest[email=[PROTECTED], password=[PROTECTED]]";
	}

	/**
	 * Rejeita qualquer campo desconhecido presente no corpo JSON da requisição, garantindo que o
	 * payload contenha apenas os campos {@code email} e {@code password} esperados.
	 *
	 * @param field nome do campo desconhecido recebido no JSON
	 * @param value valor associado ao campo desconhecido
	 * @throws IllegalArgumentException sempre que um campo não mapeado é encontrado no payload
	 */
	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown login field: " + field);
	}
}
