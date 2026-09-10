package com.spacefit.catalog.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Classe utilitária de validação e normalização de valores monetários usados
 * pelo domínio do catálogo (preços, custos, preços promocionais). Garante que
 * os valores sejam não nulos, não negativos e representados com no máximo
 * duas casas decimais e precisão suportada.
 */
public final class MoneyValues {

	/** Classe utilitária: impede instanciação. */
	private MoneyValues() {
	}

	/**
	 * Valida que o valor monetário informado não é nulo, não é negativo e possui
	 * escala e precisão compatíveis com o armazenamento suportado, retornando-o
	 * normalizado com duas casas decimais.
	 *
	 * @param value valor monetário a validar
	 * @param field nome do campo, usado para compor a mensagem de erro
	 * @return o valor normalizado com escala de duas casas decimais
	 * @throws DomainValidationException se o valor for nulo, negativo, exceder a
	 *         precisão suportada ou possuir mais de duas casas decimais
	 */
	public static BigDecimal nonNegative(BigDecimal value, String field) {
		if (value == null) {
			throw new DomainValidationException(field + " is required");
		}
		if (value.signum() < 0) {
			throw new DomainValidationException(field + " cannot be negative");
		}
		try {
			BigDecimal normalized = value.setScale(2, RoundingMode.UNNECESSARY);
			if (normalized.precision() > 19) {
				throw new DomainValidationException(field + " exceeds the supported precision");
			}
			return normalized;
		} catch (ArithmeticException exception) {
			throw new DomainValidationException(field + " cannot have more than two decimal places");
		}
	}
}
