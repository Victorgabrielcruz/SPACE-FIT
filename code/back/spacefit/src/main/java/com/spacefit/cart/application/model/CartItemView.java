package com.spacefit.cart.application.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Representação enriquecida de um item do carrinho.
 *
 * @param itemId identificador do item
 * @param productId produto pai da variante
 * @param productVariantId variante selecionada
 * @param productName nome atual do produto
 * @param sku código atual da variante
 * @param imageUrl imagem atual, que pode ser nula
 * @param quantity quantidade no carrinho
 * @param unitPrice preço unitário atual
 * @param lineTotal preço unitário multiplicado pela quantidade
 * @param availableQuantity estoque informado pelo Catalog
 * @param sellable indica se o Catalog aceita a quantidade solicitada
 */
public record CartItemView(UUID itemId, UUID productId, UUID productVariantId,
		String productName, String sku, String imageUrl, int quantity, BigDecimal unitPrice,
		BigDecimal lineTotal, long availableQuantity, boolean sellable) {}
