package com.spacefit.cart.application;

import com.spacefit.cart.application.model.CartItemView;
import com.spacefit.cart.application.model.CartView;
import com.spacefit.cart.domain.cart.Cart;
import com.spacefit.cart.domain.cart.CartItem;
import com.spacefit.catalog.CatalogQuote;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Converte o agregado e as cotações atuais em um modelo de leitura do carrinho. */
final class CartViewMapper {

	private static final String CURRENCY = "BRL";

	/** Impede instanciação de utilitário estático. */
	private CartViewMapper() {
	}

	/**
	 * Enriquece todos os itens e calcula totais monetários em BRL.
	 *
	 * @param cart agregado a apresentar
	 * @param quotes cotações indexadas por variante
	 * @return visão completa do carrinho
	 */
	static CartView toView(Cart cart, Map<UUID, CatalogQuote> quotes) {
		BigDecimal subtotal = new BigDecimal("0.00");
		List<CartItemView> items = new ArrayList<>();
		for (CartItem item : cart.items()) {
			CatalogQuote quote = quotes.get(item.productVariantId());
			if (quote == null) {
				throw new CatalogQuoteMismatchException("Catalog quote is missing a cart variant");
			}
			BigDecimal unitPrice = normalizedPrice(quote.unitPrice());
			BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.quantity().value()))
					.setScale(2, RoundingMode.UNNECESSARY);
			subtotal = subtotal.add(lineTotal);
			items.add(new CartItemView(item.id(), quote.productId(), item.productVariantId(),
					quote.productName(), quote.sku(), quote.imageUrl(), item.quantity().value(), unitPrice,
					lineTotal, quote.availableQuantity(), quote.sellable()));
		}
		return new CartView(cart.id(), items, subtotal.setScale(2, RoundingMode.UNNECESSARY),
				CURRENCY, cart.updatedAt(), cart.version());
	}

	/** Exige preço não negativo com no máximo duas casas decimais. */
	private static BigDecimal normalizedPrice(BigDecimal price) {
		if (price == null || price.signum() < 0) {
			throw new CatalogQuoteMismatchException("Catalog unit price must be non-negative");
		}
		try {
			return price.setScale(2, RoundingMode.UNNECESSARY);
		} catch (ArithmeticException exception) {
			throw new CatalogQuoteMismatchException("Catalog unit price must have at most two decimal places");
		}
	}
}
