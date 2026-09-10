package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Contrato de preço e disponibilidade voltado a Cart e Order. O custo unitário é
 * deliberadamente omitido, pois é uma informação restrita aos boundaries de Order e Sales.
 *
 * @param productId identificador do produto cotado
 * @param productVariantId identificador da variante do produto cotada
 * @param productName nome do produto no momento da cotação
 * @param sku SKU da variante cotada
 * @param imageUrl URL da imagem principal do produto para exibição no carrinho
 * @param unitPrice preço unitário efetivo aplicado à variante
 * @param requestedQuantity quantidade solicitada
 * @param availableQuantity quantidade disponível em estoque (quantidade menos quantidade reservada)
 * @param sellable indica se a variante está disponível para venda
 */
public record CatalogQuote(UUID productId, UUID productVariantId, String productName, String sku,
		String imageUrl, BigDecimal unitPrice, long requestedQuantity, long availableQuantity,
		boolean sellable) {}
