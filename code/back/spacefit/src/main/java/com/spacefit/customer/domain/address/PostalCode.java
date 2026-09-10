package com.spacefit.customer.domain.address;

import com.spacefit.customer.domain.DomainValidationException;

import java.util.regex.Pattern;

/**
 * Value object que representa o CEP (Código de Endereçamento Postal)
 * brasileiro de um {@link Address}.
 *
 * <p>Aceita entrada com ou sem hífen/espaço separador, mas normaliza e
 * armazena internamente sempre como 8 dígitos contíguos, formatando apenas na
 * apresentação através de {@link #formatted()}. Nenhuma validação de
 * existência real do CEP é realizada: apenas o formato de 8 dígitos é
 * verificado (regra 11: "Não validar existência real do CEP sem integração
 * externa no MVP"), portanto um CEP sintaticamente válido pode não
 * corresponder a um endereço real.</p>
 *
 * @param value CEP normalizado, contendo exatamente 8 dígitos numéricos
 */
public record PostalCode(String value) {

	private static final Pattern ACCEPTED_INPUT = Pattern.compile("^[0-9]{5}[ -]?[0-9]{3}$");

	/**
	 * Valida e normaliza o CEP informado, removendo hífen e espaço
	 * separadores.
	 *
	 * @throws DomainValidationException se o valor for nulo, vazio ou não
	 *     contiver exatamente 8 dígitos no formato {@code 99999-999} ou
	 *     {@code 99999999}
	 */
	public PostalCode {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Postal code is required");
		}
		String input = value.trim();
		if (!ACCEPTED_INPUT.matcher(input).matches()) {
			throw new DomainValidationException("Postal code must contain exactly 8 digits");
		}
		value = input.replace("-", "").replace(" ", "");
	}

	/**
	 * Cria uma instância de {@link PostalCode} a partir do texto informado.
	 *
	 * @param value CEP em formato bruto (com ou sem separador)
	 * @return o {@link PostalCode} normalizado
	 * @throws DomainValidationException se o valor informado for inválido
	 */
	public static PostalCode of(String value) {
		return new PostalCode(value);
	}

	/**
	 * Formata o CEP para apresentação, no padrão {@code 99999-999}.
	 *
	 * @return o CEP formatado com hífen separador
	 */
	public String formatted() {
		return value.substring(0, 5) + "-" + value.substring(5);
	}

	/**
	 * Retorna a representação textual do CEP normalizado (sem separador).
	 *
	 * @return os 8 dígitos do CEP
	 */
	@Override
	public String toString() {
		return value;
	}
}
