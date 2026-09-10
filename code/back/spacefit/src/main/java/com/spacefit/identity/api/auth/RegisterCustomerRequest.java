package com.spacefit.identity.api.auth;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO de requisição usado para registrar um novo cliente no e-commerce SPACE-FIT.
 *
 * <p>O método {@link #toString()} é sobrescrito para evitar o vazamento de dados pessoais e
 * credenciais em logs.</p>
 *
 * @param email endereço de e-mail do novo cliente, obrigatório, válido e com no máximo 320
 *              caracteres
 * @param password senha em texto puro escolhida pelo cliente, obrigatória e com tamanho entre 12
 *                 e 64 caracteres
 * @param fullName nome completo do cliente, obrigatório, com tamanho entre 2 e 160 caracteres
 * @param phone telefone de contato do cliente; pode ser vazio ou deve seguir um padrão de
 *              formatação válido (dígitos, espaços, parênteses, sinais de mais, ponto e hífen)
 */
public record RegisterCustomerRequest(
		@NotBlank @Email @Size(max = 320) String email,
		@NotBlank @Size(min = 12, max = 64) String password,
		@NotBlank @Size(min = 2, max = 160) String fullName,
		@Pattern(regexp = "^$|^[0-9+() .-]{8,30}$", message = "must be a valid phone number") String phone) {

	/**
	 * Retorna uma representação textual segura da requisição, ocultando todos os campos para
	 * evitar exposição de dados pessoais e credenciais em logs.
	 *
	 * @return representação textual sem dados sensíveis
	 */
	@Override
	public String toString() {
		return "RegisterCustomerRequest[fields=[PROTECTED], password=[PROTECTED]]";
	}

	/**
	 * Rejeita qualquer campo desconhecido presente no corpo JSON da requisição, garantindo que o
	 * payload contenha apenas os campos esperados de registro.
	 *
	 * @param field nome do campo desconhecido recebido no JSON
	 * @param value valor associado ao campo desconhecido
	 * @throws IllegalArgumentException sempre que um campo não mapeado é encontrado no payload
	 */
	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown registration field: " + field);
	}
}
