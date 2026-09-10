package com.spacefit.catalog.application.model;

import java.util.UUID;
import java.math.BigDecimal;

/**
 * Dados consolidados necessários para a impressão física de uma etiqueta (label) de produto,
 * combinando informações da etiqueta, do produto, da categoria e da variante em uma única projeção.
 *
 * @param labelId identificador da etiqueta a ser impressa
 * @param code código legível (human-readable) da etiqueta
 * @param barcode código de barras da etiqueta
 * @param productId identificador do produto associado à etiqueta
 * @param productName nome do produto associado à etiqueta
 * @param categoryId identificador da categoria do produto
 * @param categoryName nome da categoria do produto
 * @param productVariantId identificador da variante (SKU) associada à etiqueta
 * @param sku código SKU da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param variantBarcode código de barras da variante
 * @param effectivePrice preço efetivo a ser impresso na etiqueta (considerando promoções, se houver)
 */
public record LabelPrintData(UUID labelId, String code, String barcode, UUID productId,
		String productName, UUID categoryId, String categoryName, UUID productVariantId,
		String sku, String color, String size, String variantBarcode, BigDecimal effectivePrice) {}
