package com.spacefit.customer.domain.customer;

import com.spacefit.customer.domain.DomainValidationException;

import java.util.regex.Pattern;

/**
 * Value object que representa um número de telefone de contato do Customer,
 * normalizado para conter apenas dígitos (e opcionalmente um prefixo
 * internacional {@code +}).
 *
 * <p>Aceita entradas com parênteses, espaços, pontos e hífens típicos de
 * formatação humana, removendo-os na normalização; não assume nem insere um
 * DDI (código de país) quando o número é informado sem o prefixo {@code +},
 * preservando a intenção original do usuário (regra 2: "telefone, quando
 * presente, é normalizado").</p>
 *
 * @param value telefone normalizado, contendo entre 8 e 15 dígitos, com
 *     prefixo {@code +} opcional quando informado em formato internacional
 */
public record PhoneNumber(String value) {

	private static final Pattern ACCEPTED_INPUT = Pattern.compile("^\\+?[0-9() .-]+$");
	private static final Pattern NON_DIGIT = Pattern.compile("\\D");

	/**
	 * Valida e normaliza o telefone informado, removendo caracteres de
	 * formatação e preservando o prefixo internacional quando presente.
	 *
	 * @throws DomainValidationException se o valor for nulo, vazio, contiver
	 *     caracteres não suportados ou não possuir entre 8 e 15 dígitos
	 */
	public PhoneNumber {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Phone number is required");
		}
		String input = value.trim();
		if (!ACCEPTED_INPUT.matcher(input).matches()) {
			throw new DomainValidationException("Phone number is invalid");
		}
		boolean international = input.startsWith("+");
		String digits = NON_DIGIT.matcher(input).replaceAll("");
		if (digits.length() < 8 || digits.length() > 15) {
			throw new DomainValidationException("Phone number must contain between 8 and 15 digits");
		}
		value = international ? "+" + digits : digits;
	}

	/**
	 * Cria uma instância de {@link PhoneNumber} a partir do texto informado.
	 *
	 * @param value telefone em formato bruto, com ou sem formatação humana
	 * @return o {@link PhoneNumber} normalizado
	 * @throws DomainValidationException se o valor informado for inválido
	 */
	public static PhoneNumber of(String value) {
		return new PhoneNumber(value);
	}

	/**
	 * Retorna a representação textual normalizada do telefone.
	 *
	 * @return o telefone normalizado
	 */
	@Override
	public String toString() {
		return value;
	}
}
