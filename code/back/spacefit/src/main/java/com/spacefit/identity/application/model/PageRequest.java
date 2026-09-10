package com.spacefit.identity.application.model;

import com.spacefit.identity.domain.DomainValidationException;

/**
 * Parâmetros de paginação usados nas consultas paginadas do módulo
 * {@code identity} (ex.: listagem de usuários e de registros de auditoria).
 *
 * @param page número da página solicitada, começando em 0; não pode ser negativo
 * @param size tamanho da página, entre 1 e 100 (inclusive)
 */
public record PageRequest(int page, int size) {

	private static final int MAX_SIZE = 100;

	/**
	 * Construtor compacto que valida os limites de página e tamanho.
	 *
	 * @throws DomainValidationException se {@code page} for negativo ou se
	 *                                    {@code size} estiver fora do intervalo permitido (1 a 100)
	 */
	public PageRequest {
		if (page < 0) {
			throw new DomainValidationException("Page cannot be negative");
		}
		if (size < 1 || size > MAX_SIZE) {
			throw new DomainValidationException("Page size must be between 1 and 100");
		}
	}
}
