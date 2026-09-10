package com.spacefit.cart.domain.cart;

/** Estados possíveis no ciclo de vida de um carrinho. */
public enum CartStatus {
	/** Carrinho aberto que ainda aceita alterações. */
	ACTIVE,
	/** Carrinho fechado após originar um pedido. */
	CONVERTED
}
