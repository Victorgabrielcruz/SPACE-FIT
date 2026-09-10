package com.spacefit.cart.infrastructure.persistence;

import com.spacefit.cart.application.CartConcurrentUpdateException;

import java.util.Locale;
import java.util.UUID;

/** Traduz violações conhecidas de unicidade em conflitos concorrentes do Cart. */
final class CartConstraintTranslator {

	/** Impede instanciação de utilitário estático. */
	private CartConstraintTranslator() {
	}

	/**
	 * @param cartId carrinho envolvido
	 * @param failure falha de persistência
	 * @return conflito do Cart para restrições conhecidas, ou a falha original
	 */
	static RuntimeException translate(UUID cartId, RuntimeException failure) {
		String messages = messages(failure);
		if (contains(messages, "uk_cart_active_customer", "cart_active_customer",
				"uk_cart_item_variant", "cart_item_cart_id_product_variant_id_key",
				"pk_cart_cart", "pk_cart_item")) {
			return new CartConcurrentUpdateException(cartId, failure);
		}
		return failure;
	}

	/** Concatena as mensagens da cadeia causal em formato comparável. */
	private static String messages(Throwable failure) {
		StringBuilder result = new StringBuilder();
		for (Throwable current = failure; current != null; current = current.getCause()) {
			if (current.getMessage() != null) {
				result.append(' ').append(current.getMessage().toLowerCase(Locale.ROOT));
			}
		}
		return result.toString();
	}

	/** Verifica se o texto contém qualquer nome de restrição conhecido. */
	private static boolean contains(String text, String... values) {
		for (String value : values) {
			if (text.contains(value)) {
				return true;
			}
		}
		return false;
	}
}
