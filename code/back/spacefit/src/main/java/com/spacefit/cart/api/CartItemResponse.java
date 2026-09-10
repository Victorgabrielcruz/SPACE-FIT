package com.spacefit.cart.api;

import com.spacefit.cart.application.model.CartItemView;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Apresentação atual do Catalog para um item do carrinho.
 *
 * <p>A disponibilidade é apenas informativa e nunca representa reserva.</p>
 *
 * @param itemId identificador do item
 * @param productId produto pai
 * @param productVariantId variante
 * @param productName nome atual
 * @param sku código comercial atual
 * @param imageUrl imagem atual
 * @param quantity quantidade desejada
 * @param unitPrice preço unitário atual
 * @param lineTotal total da linha
 * @param availableQuantity disponibilidade atual
 * @param sellable indica se a quantidade pode ser vendida agora
 */
public record CartItemResponse(UUID itemId, UUID productId, UUID productVariantId,
		String productName, String sku, String imageUrl, int quantity, BigDecimal unitPrice,
		BigDecimal lineTotal, long availableQuantity, boolean sellable) {

	/** @return contrato HTTP construído a partir da visão de aplicação */
	static CartItemResponse from(CartItemView view) {
		return new CartItemResponse(view.itemId(), view.productId(), view.productVariantId(),
				view.productName(), view.sku(), view.imageUrl(), view.quantity(), view.unitPrice(),
				view.lineTotal(), view.availableQuantity(), view.sellable());
	}
}
