package com.spacefit.customer.domain.address;

import com.spacefit.customer.domain.DomainValidationException;

import java.util.Locale;

/**
 * Enumeração das 27 unidades federativas (UFs) brasileiras válidas para o
 * campo {@code state} de {@link Address} (regra 6: "País é BR no MVP e UF
 * deve ser válida").
 *
 * <p>É persistida pela sigla (por exemplo, {@code SP}, {@code RJ}) e não
 * carrega nome completo ou região, mantendo o modelo mínimo exigido pelo
 * MVP.</p>
 */
public enum BrazilianState {
	AC, AL, AP, AM, BA, CE, DF, ES, GO, MA, MT, MS, MG, PA, PB, PR, PE, PI, RJ, RN, RS, RO, RR, SC, SP, SE, TO;

	/**
	 * Converte um texto (com ou sem variação de caixa/espaços) na constante de
	 * UF correspondente.
	 *
	 * @param value sigla da UF informada pelo chamador
	 * @return a constante {@link BrazilianState} correspondente
	 * @throws DomainValidationException se o valor for nulo, vazio ou não
	 *     corresponder a nenhuma das 27 UFs válidas
	 */
	public static BrazilianState from(String value) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Brazilian state is required");
		}
		try {
			return valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new DomainValidationException("Brazilian state is invalid");
		}
	}
}
