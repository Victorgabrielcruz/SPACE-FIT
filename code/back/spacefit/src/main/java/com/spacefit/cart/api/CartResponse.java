package com.spacefit.cart.api;

import com.spacefit.cart.application.model.CartView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Resposta HTTP do carrinho atual.
 *
 * @param id identificador do carrinho
 * @param items itens enriquecidos
 * @param subtotal subtotal monetário
 * @param currency moeda do subtotal
 * @param updatedAt última atualização
 * @param version versão para controle de concorrência no checkout
 */
public record CartResponse(UUID id, List<CartItemResponse> items, BigDecimal subtotal,
		String currency, Instant updatedAt, long version) {

	/** Faz uma cópia defensiva dos itens. */
	public CartResponse {
		items = List.copyOf(items);
	}

	/**
	 * Converte o modelo de aplicação para o contrato HTTP.
	 *
	 * @param view visão produzida pelo caso de uso
	 * @return resposta serializável
	 */
	static CartResponse from(CartView view) {
		return new CartResponse(view.id(), view.items().stream().map(CartItemResponse::from).toList(),
				view.subtotal(), view.currency(), view.updatedAt(), view.version());
	}
}
