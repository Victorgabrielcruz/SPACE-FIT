package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Value Object que representa um endereço de e-mail já normalizado (sem espaços nas
 * extremidades e em caixa baixa) e validado sintaticamente.
 *
 * <p>Toda vez que um e-mail entra no domínio, deve ser convertido para {@code NormalizedEmail}
 * para garantir consistência nas comparações (por exemplo, ao verificar duplicidade de cadastro)
 * e evitar problemas de case-sensitivity.</p>
 *
 * @param value o e-mail já normalizado (minúsculo, sem espaços nas extremidades)
 */
public record NormalizedEmail(String value) {

	private static final int MAX_LENGTH = 254;
	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

	/**
	 * Construtor canônico compacto que normaliza (trim + minúsculas) e valida o e-mail informado.
	 *
	 * @throws DomainValidationException se {@code value} for nulo, em branco, exceder
	 *         {@value #MAX_LENGTH} caracteres ou não corresponder ao formato básico de e-mail
	 */
	public NormalizedEmail {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Email is required");
		}
		value = value.trim().toLowerCase(Locale.ROOT);
		if (value.length() > MAX_LENGTH || !EMAIL_PATTERN.matcher(value).matches()) {
			throw new DomainValidationException("Email is invalid");
		}
	}

	/**
	 * Factory method de conveniência equivalente a chamar o construtor canônico diretamente.
	 *
	 * @param rawEmail e-mail bruto informado pelo usuário, ainda não normalizado
	 * @return uma nova instância de {@code NormalizedEmail} já normalizada e validada
	 * @throws DomainValidationException se {@code rawEmail} for inválido
	 */
	public static NormalizedEmail of(String rawEmail) {
		return new NormalizedEmail(rawEmail);
	}

	/**
	 * @return a representação textual do e-mail normalizado, idêntica a {@link #value()}
	 */
	@Override
	public String toString() {
		return value;
	}
}
