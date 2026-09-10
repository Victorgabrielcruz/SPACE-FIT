package com.spacefit.catalog.domain;

/**
 * Exceção de domínio que representa um conflito de estado no módulo de catálogo,
 * como violação de unicidade, hierarquia inválida ou disputa concorrente sobre um
 * mesmo recurso (por exemplo, categoria, variante de produto ou reserva de estoque).
 */
public class CatalogConflictException extends CatalogDomainException {

	/**
	 * Cria a exceção de conflito com a mensagem descritiva do problema encontrado.
	 *
	 * @param message descrição do conflito de domínio detectado
	 */
	public CatalogConflictException(String message) {
		super(message);
	}
}
