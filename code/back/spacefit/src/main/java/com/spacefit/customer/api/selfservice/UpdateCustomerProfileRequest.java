package com.spacefit.customer.api.selfservice;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO de requisição para {@code PUT /api/v1/customers/me}, usado para
 * atualizar o nome e/ou telefone do perfil do cliente autenticado. Não
 * aceita {@code userId}, {@code customerId} nem {@code active}; propriedades
 * desconhecidas são rejeitadas via {@link #rejectUnknownField} para impedir
 * mass assignment.
 *
 * @param fullName novo nome completo do cliente
 * @param phone novo telefone em formato bruto (8 a 15 dígitos), opcional
 */
public record UpdateCustomerProfileRequest(
		@NotBlank @Size(min = 2, max = 160) String fullName,
		@Pattern(
				regexp = "^(?:[ \\t]*|(?=(?:\\D*\\d){8,15}\\D*$)\\+?[0-9() .-]+)$",
				message = "must contain between 8 and 15 digits in a valid phone format")
		String phone) {

	/**
	 * Rejeita qualquer propriedade JSON não mapeada nos campos do record,
	 * prevenindo mass assignment de campos não suportados (por exemplo,
	 * {@code userId} ou {@code active}).
	 *
	 * @param field nome da propriedade JSON desconhecida recebida
	 * @param value valor da propriedade desconhecida recebida
	 * @throws IllegalArgumentException sempre, identificando o campo desconhecido
	 */
	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown customer profile field: " + field);
	}
}
