package com.spacefit.cart.api;

import com.spacefit.cart.application.model.CartItemView;

import java.math.BigDecimal;
import java.util.UUID;

/** Current Catalog presentation; availability is advisory and never represents a reservation. */
public record CartItemResponse(UUID itemId, UUID productId, UUID productVariantId,
		String productName, String sku, String imageUrl, int quantity, BigDecimal unitPrice,
		BigDecimal lineTotal, long availableQuantity, boolean sellable) {

	static CartItemResponse from(CartItemView view) {
		return new CartItemResponse(view.itemId(), view.productId(), view.productVariantId(),
				view.productName(), view.sku(), view.imageUrl(), view.quantity(), view.unitPrice(),
				view.lineTotal(), view.availableQuantity(), view.sellable());
	}
}
