package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Projeção de variante voltada à exibição pública (vendável). Custo e informações internas de
 * estoque são deliberadamente omitidos deste contrato.
 *
 * @param id identificador da variante
 * @param sku SKU da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param barcode código de barras da variante
 * @param price preço efetivo exibido na vitrine para esta variante
 */
public record StorefrontVariantView(UUID id, String sku, String color, String size,
		String barcode, BigDecimal price) {}
