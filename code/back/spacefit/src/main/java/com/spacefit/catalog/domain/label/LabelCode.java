package com.spacefit.catalog.domain.label;

import com.spacefit.catalog.domain.DomainValidationException;

import java.util.Locale;

/**
 * Código de etiqueta único gerado a partir de uma sequência numérica, seguindo
 * o formato {@code SF-00000000}. Deve ser sempre obtido por meio de uma
 * sequence de banco de dados (nunca por cálculo de MAX()), garantindo unicidade
 * mesmo sob concorrência.
 *
 * @param value código da etiqueta no formato SF-00000000
 */
public record LabelCode(String value) {

	private static final long MAX_SEQUENCE = 99_999_999L;

	/**
	 * Valida e normaliza o valor do código ao construir o record.
	 *
	 * @throws DomainValidationException se o valor for nulo ou não seguir o
	 *         formato SF-00000000
	 */
	public LabelCode {
		if (value == null) {
			throw new DomainValidationException("Label code is required");
		}
		value = value.strip().toUpperCase(Locale.ROOT);
		if (!value.matches("SF-[0-9]{8}")) {
			throw new DomainValidationException("Label code must follow SF-00000000 format");
		}
	}

	/**
	 * Cria um código de etiqueta a partir do próximo valor de uma sequence.
	 *
	 * @param sequence valor da sequence, deve estar entre 1 e {@link #MAX_SEQUENCE}
	 * @return o código de etiqueta correspondente, formatado com zeros à esquerda
	 * @throws DomainValidationException se a sequência estiver fora do intervalo suportado
	 */
	public static LabelCode fromSequence(long sequence) {
		if (sequence <= 0 || sequence > MAX_SEQUENCE) {
			throw new DomainValidationException("Label sequence is outside the supported range");
		}
		return new LabelCode("SF-%08d".formatted(sequence));
	}
}
