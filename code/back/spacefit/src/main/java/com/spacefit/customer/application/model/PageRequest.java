package com.spacefit.customer.application.model;

import com.spacefit.customer.domain.DomainValidationException;

/**
 * Parâmetros de paginação usados nas consultas administrativas de clientes.
 *
 * @param page número da página, começando em zero
 * @param size quantidade de itens por página, entre 1 e 100
 */
public record PageRequest(int page, int size) {

	/**
	 * Valida os limites de página e tamanho.
	 *
	 * @throws DomainValidationException se {@code page} for negativo ou
	 *     {@code size} estiver fora do intervalo de 1 a 100
	 */
	public PageRequest {
		if (page < 0) {
			throw new DomainValidationException("Page cannot be negative");
		}
		if (size < 1 || size > 100) {
			throw new DomainValidationException("Page size must be between 1 and 100");
		}
	}
}
