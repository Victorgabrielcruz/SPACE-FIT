package com.spacefit.catalog.application.model;

import com.spacefit.catalog.domain.DomainValidationException;

/**
 * Critério de paginação genérico utilizado pelas consultas do módulo de catálogo.
 *
 * <p>O construtor compacto valida os limites de paginação, lançando
 * {@link DomainValidationException} quando {@code page} é negativo ou quando {@code size}
 * está fora do intervalo permitido (entre 1 e 100).</p>
 *
 * @param page número da página solicitada (0-indexado)
 * @param size quantidade de itens por página (entre 1 e 100)
 */
public record PageRequest(int page, int size) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public PageRequest {
		if (page < 0 || size < 1 || size > 100) {
			throw new DomainValidationException("Page must be non-negative and size between 1 and 100");
		}
	}
}
