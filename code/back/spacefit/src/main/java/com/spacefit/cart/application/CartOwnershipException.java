package com.spacefit.cart.application;

/** Oculta carrinhos de outros clientes como recurso indisponível ao solicitante. */
public final class CartOwnershipException extends CartApplicationException {

	/** Cria a falha de propriedade sem revelar dados de outro cliente. */
	public CartOwnershipException() {
		super("Cart is not available for the authenticated customer");
	}
}
