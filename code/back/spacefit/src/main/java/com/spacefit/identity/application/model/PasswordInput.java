package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.DomainValidationException;

import java.util.Arrays;

/**
 * Encapsula uma senha em texto puro fornecida pelo usuário, tratando-a como
 * material sensível: valida seu comprimento, impede exposição acidental em
 * logs (via {@link #toString()}) e permite a limpeza explícita da memória
 * através de {@link #close()} assim que a senha não for mais necessária
 * (ex.: após ser usada para autenticação ou geração de hash).
 */
public final class PasswordInput implements AutoCloseable {

	private static final int MIN_LENGTH = 12;
	private static final int MAX_LENGTH = 64;

	private final char[] value;

	/**
	 * Cria um novo {@link PasswordInput} a partir do array de caracteres da senha,
	 * validando seu comprimento em pontos de código (code points).
	 *
	 * @param value array de caracteres contendo a senha em texto puro; é
	 *              clonado internamente para evitar que alterações externas
	 *              afetem o valor armazenado
	 * @throws DomainValidationException se {@code value} for {@code null} ou se
	 *                                    seu comprimento não estiver entre 12 e 64 caracteres
	 */
	public PasswordInput(char[] value) {
		if (value == null) {
			throw new DomainValidationException("Password is required");
		}
		int codePoints = Character.codePointCount(value, 0, value.length);
		if (codePoints < MIN_LENGTH || codePoints > MAX_LENGTH) {
			throw new DomainValidationException("Password must contain between 12 and 64 characters");
		}
		this.value = value.clone();
	}

	/**
	 * Retorna uma cópia do array de caracteres da senha, para uso pontual (ex.:
	 * autenticação, geração de hash). O chamador é responsável por limpar
	 * (zerar) a cópia retornada assim que não precisar mais dela.
	 *
	 * @return uma cópia do array de caracteres da senha
	 */
	public char[] copy() {
		return value.clone();
	}

	/**
	 * Zera todos os caracteres do array interno, garantindo que a senha não
	 * permaneça na memória além do necessário.
	 */
	@Override
	public void close() {
		Arrays.fill(value, '\0');
	}

	/**
	 * Retorna uma representação textual segura que nunca expõe a senha real,
	 * evitando vazamento acidental em logs.
	 *
	 * @return sempre a string literal {@code "[PROTECTED]"}
	 */
	@Override
	public String toString() {
		return "[PROTECTED]";
	}
}
