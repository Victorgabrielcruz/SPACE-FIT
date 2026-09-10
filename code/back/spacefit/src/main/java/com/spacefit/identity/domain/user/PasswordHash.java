package com.spacefit.identity.domain.user;

import com.spacefit.identity.domain.DomainValidationException;

/**
 * Value Object que representa o hash de senha de um usuário, já processado por um algoritmo de
 * hashing seguro (por exemplo, BCrypt) fora do domínio.
 *
 * <p>Esta classe nunca armazena a senha em texto plano; apenas envolve o valor já hasheado,
 * validando seu tamanho e presença. O método {@link #toString()} é sobrescrito para nunca expor
 * o valor real do hash em logs, mensagens de exceção ou depuração, retornando sempre
 * {@code "[PROTECTED]"}.</p>
 *
 * @param value o hash de senha já calculado (nunca a senha em texto plano)
 */
public record PasswordHash(String value) {

	private static final int MAX_LENGTH = 255;

	/**
	 * Construtor canônico compacto que normaliza (trim) e valida o hash de senha informado.
	 *
	 * @throws DomainValidationException se {@code value} for nulo, em branco ou exceder
	 *         {@value #MAX_LENGTH} caracteres
	 */
	public PasswordHash {
		if (value == null || value.isBlank()) {
			throw new DomainValidationException("Password hash is required");
		}
		value = value.trim();
		if (value.length() > MAX_LENGTH) {
			throw new DomainValidationException("Password hash exceeds 255 characters");
		}
	}

	/**
	 * Sobrescrito deliberadamente para não vazar o valor real do hash em logs ou mensagens de erro.
	 *
	 * @return sempre a string literal {@code "[PROTECTED]"}
	 */
	@Override
	public String toString() {
		return "[PROTECTED]";
	}
}
