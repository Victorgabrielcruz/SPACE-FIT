package com.spacefit.cart;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Estado imutável do carrinho fornecido ao checkout sem expor o agregado interno.
 *
 * @param cartId identificador do carrinho
 * @param version versão que deverá ser confirmada na conversão
 * @param customerId proprietário autenticado
 * @param items itens escolhidos para o pedido
 */
public record CartSnapshot(UUID cartId, long version, UUID customerId, List<CartSnapshotItem> items) {

	/** Valida identidade, versão e a presença de pelo menos um item. */
	public CartSnapshot {
		Objects.requireNonNull(cartId, "Cart snapshot id is required");
		Objects.requireNonNull(customerId, "Cart snapshot customer id is required");
		if (version < 0) {
			throw new IllegalArgumentException("Cart snapshot version cannot be negative");
		}
		items = List.copyOf(Objects.requireNonNull(items, "Cart snapshot items are required"));
		if (items.isEmpty()) {
			throw new IllegalArgumentException("Cart snapshot requires selected items");
		}
	}
}
