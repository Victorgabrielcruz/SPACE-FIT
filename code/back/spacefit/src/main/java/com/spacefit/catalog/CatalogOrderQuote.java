package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Cotação de checkout com o registro histórico de custo unitário, exposta somente no boundary
 * voltado ao módulo Order (não disponível em Cart ou na vitrine pública).
 *
 * @param productId identificador do produto cotado
 * @param productVariantId identificador da variante do produto cotada
 * @param productName nome do produto no momento da cotação
 * @param sku SKU da variante cotada
 * @param unitPrice preço unitário efetivo aplicado à variante
 * @param unitCost custo unitário histórico da variante, usado para apuração do pedido
 * @param requestedQuantity quantidade solicitada no pedido
 * @param availableQuantity quantidade disponível em estoque (quantidade menos quantidade reservada)
 * @param sellable indica se a variante está disponível para venda
 */
public record CatalogOrderQuote(UUID productId, UUID productVariantId, String productName, String sku,
		BigDecimal unitPrice, BigDecimal unitCost, long requestedQuantity,
		long availableQuantity, boolean sellable) {}
