package com.spacefit.catalog.domain.stock;

import com.spacefit.catalog.domain.CatalogConflictException;

/**
 * Exceção lançada quando uma operação de estoque exige mais unidades disponíveis
 * (quantidade física menos reservada) do que as atualmente existentes para a
 * variante de produto envolvida.
 */
public final class InsufficientStockException extends CatalogConflictException {

	/**
	 * Cria a exceção com a mensagem padrão de estoque disponível insuficiente.
	 */
	public InsufficientStockException() {
		super("Insufficient available stock");
	}
}
