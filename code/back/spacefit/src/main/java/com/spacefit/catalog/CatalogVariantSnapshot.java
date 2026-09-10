package com.spacefit.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Projeção estável de uma variante de produto, sem custo interno ou estado de persistência.
 *
 * @param id identificador da variante
 * @param sku SKU da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param barcode código de barras da variante
 * @param unitPrice preço unitário efetivo da variante ({@code variant.price ?? product.promotionalPrice ?? product.price})
 * @param active indica se a variante está ativa e disponível para operações do catálogo
 */
public record CatalogVariantSnapshot(UUID id, String sku, String color, String size,
		String barcode, BigDecimal unitPrice, boolean active) {}
