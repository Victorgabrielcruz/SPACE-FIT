package com.spacefit.customer.api.selfservice;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO de requisição para {@code POST /api/v1/customers/me/addresses}, usado
 * para criar um novo endereço do cliente autenticado. Não aceita
 * {@code customerId}; propriedades desconhecidas são rejeitadas via
 * {@link #rejectUnknownField} para impedir mass assignment.
 *
 * @param label rótulo opcional do endereço (por exemplo, "Casa")
 * @param recipientName nome do destinatário
 * @param postalCode CEP em formato de 8 dígitos, com ou sem hífen
 * @param street logradouro
 * @param number número do imóvel
 * @param complement complemento opcional
 * @param neighborhood bairro
 * @param city cidade
 * @param state sigla da UF brasileira
 * @param country país, deve ser {@code BR}
 * @param primary indica se o endereço deve ser explicitamente promovido a principal
 */
public record CreateAddressRequest(
		@Size(max = 60) String label,
		@NotBlank @Size(min = 2, max = 160) String recipientName,
		@NotBlank @Pattern(regexp = "^[0-9]{5}[ -]?[0-9]{3}$", message = "must be a valid 8-digit CEP") String postalCode,
		@NotBlank @Size(min = 2, max = 160) String street,
		@NotBlank @Size(max = 30) String number,
		@Size(max = 120) String complement,
		@NotBlank @Size(min = 2, max = 100) String neighborhood,
		@NotBlank @Size(min = 2, max = 100) String city,
		@NotBlank @Pattern(
				regexp = "(?i)^(AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO)$",
				message = "must be a valid Brazilian state code") String state,
		@NotBlank @Pattern(regexp = "(?i)^BR$", message = "must be BR") String country,
		boolean primary) {

	/**
	 * Rejeita qualquer propriedade JSON não mapeada nos campos do record,
	 * prevenindo mass assignment de campos não suportados (por exemplo,
	 * {@code customerId} ou {@code active}).
	 *
	 * @param field nome da propriedade JSON desconhecida recebida
	 * @param value valor da propriedade desconhecida recebida
	 * @throws IllegalArgumentException sempre, identificando o campo desconhecido
	 */
	@JsonAnySetter
	public void rejectUnknownField(String field, Object value) {
		throw new IllegalArgumentException("Unknown address field: " + field);
	}
}
