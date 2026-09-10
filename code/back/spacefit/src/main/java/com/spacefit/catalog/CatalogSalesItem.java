package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Projeção operacional voltada ao ponto de venda (POS). O custo unitário é deliberadamente
 * exclusivo ao boundary de Sales, não sendo exposto em Cart, Order ou na vitrine pública.
 *
 * @param productId identificador do produto
 * @param productVariantId identificador da variante do produto
 * @param productName nome do produto
 * @param sku SKU da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param unitPrice preço unitário efetivo aplicado à variante
 * @param unitCost custo unitário da variante, usado para apuração de venda no ponto de venda
 * @param availableQuantity quantidade disponível em estoque (quantidade menos quantidade reservada)
 * @param sellable indica se a variante está disponível para venda
 */
public record CatalogSalesItem(UUID productId, UUID productVariantId, String productName,
		String sku, String color, String size, BigDecimal unitPrice, BigDecimal unitCost,
		long availableQuantity, boolean sellable) {}
