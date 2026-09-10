package com.spacefit.cart.application.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Modelo de leitura do carrinho enriquecido por informações atuais do Catalog.
 *
 * @param id identificador do carrinho
 * @param items itens apresentados ao cliente
 * @param subtotal soma dos totais das linhas
 * @param currency código da moeda
 * @param updatedAt instante da última alteração
 * @param version versão usada pelo checkout
 */
public record CartView(UUID id, List<CartItemView> items, BigDecimal subtotal,
		String currency, Instant updatedAt, long version) {

	/** Faz uma cópia defensiva da coleção de itens. */
	public CartView {
		items = List.copyOf(items);
	}
}
