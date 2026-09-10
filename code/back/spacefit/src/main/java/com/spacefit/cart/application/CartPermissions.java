package com.spacefit.cart.application;

/** Nomes de permissões e expressões reutilizáveis de segurança do Cart. */
public final class CartPermissions {

	/** Autoridade que permite administrar o próprio carrinho. */
	public static final String CART_MANAGE_OWN = "CART_MANAGE_OWN";
	/** Expressão Spring Security equivalente à autoridade de administração própria. */
	public static final String HAS_CART_MANAGE_OWN = "hasAuthority('CART_MANAGE_OWN')";

	/** Impede instanciação da classe de constantes. */
	private CartPermissions() {
	}
}
