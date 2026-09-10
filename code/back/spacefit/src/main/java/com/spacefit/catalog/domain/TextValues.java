package com.spacefit.catalog.domain;

/**
 * Classe utilitária de validação e normalização de valores textuais usados
 * pelo domínio do catálogo (nomes, descrições, códigos), garantindo que
 * campos obrigatórios não sejam vazios e que todos respeitem um tamanho
 * máximo, com remoção de espaços nas extremidades.
 */
public final class TextValues {

	/** Classe utilitária: impede instanciação. */
	private TextValues() {
	}

	/**
	 * Valida que o texto informado é obrigatório (não nulo e não em branco) e não
	 * excede o tamanho máximo permitido, retornando-o normalizado (sem espaços
	 * nas extremidades).
	 *
	 * @param value texto a validar
	 * @param maxLength tamanho máximo permitido
	 * @param field nome do campo, usado para compor a mensagem de erro
	 * @return o texto normalizado
	 * @throws DomainValidationException se o texto for nulo, em branco ou exceder
	 *         o tamanho máximo permitido
	 */
	public static String required(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException(field + " is required");
		}
		String normalized = value.strip();
		if (normalized.length() > maxLength) {
			throw new DomainValidationException(field + " cannot exceed " + maxLength + " characters");
		}
		return normalized;
	}

	/**
	 * Valida um texto opcional: retorna {@code null} quando o valor é nulo ou em
	 * branco, ou aplica as mesmas regras de {@link #required(String, int, String)}
	 * caso contrário.
	 *
	 * @param value texto a validar, podendo ser nulo ou em branco
	 * @param maxLength tamanho máximo permitido
	 * @param field nome do campo, usado para compor a mensagem de erro
	 * @return o texto normalizado, ou {@code null} se não informado
	 * @throws DomainValidationException se o texto exceder o tamanho máximo permitido
	 */
	public static String optional(String value, int maxLength, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return required(value, maxLength, field);
	}
}
