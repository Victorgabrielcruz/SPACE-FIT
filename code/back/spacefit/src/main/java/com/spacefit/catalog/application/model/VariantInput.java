package com.spacefit.catalog.application.model;

import java.math.BigDecimal;

/**
 * Comando de entrada com os dados de uma variante (SKU) a ser criada junto com um produto.
 *
 * @param sku código SKU único da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param barcode código de barras da variante
 * @param cost custo unitário de aquisição da variante
 * @param price preço unitário de venda da variante
 * @param initialQuantity quantidade física inicial da variante
 */
public record VariantInput(String sku, String color, String size, String barcode,
		BigDecimal cost, BigDecimal price, long initialQuantity) {

	/** Mantém compatibilidade com fluxos que criam a variante com estoque zerado. */
	public VariantInput(String sku, String color, String size, String barcode,
			BigDecimal cost, BigDecimal price) {
		this(sku, color, size, barcode, cost, price, 0);
	}
}
