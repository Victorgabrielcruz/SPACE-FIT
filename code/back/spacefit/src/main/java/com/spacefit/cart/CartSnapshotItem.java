package com.spacefit.cart;

import java.util.Objects;
import java.util.UUID;

/**
 * Item imutável de uma fotografia do carrinho entregue ao checkout.
 *
 * @param cartItemId identificador do item selecionado
 * @param productVariantId variante que deverá compor o pedido
 * @param quantity quantidade selecionada
 */
public record CartSnapshotItem(UUID cartItemId, UUID productVariantId, int quantity) {

	/** Valida que os identificadores existam e que a quantidade seja positiva. */
	public CartSnapshotItem {
		Objects.requireNonNull(cartItemId, "Cart snapshot item id is required");
		Objects.requireNonNull(productVariantId, "Cart snapshot variant id is required");
		if (quantity <= 0) {
			throw new IllegalArgumentException("Cart snapshot quantity must be positive");
		}
	}
}
