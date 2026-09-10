package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * View de leitura utilizada em telas de vendas para exibir um item vendável do catálogo,
 * combinando dados do produto, da variante e da disponibilidade em estoque.
 *
 * @param productId identificador do produto
 * @param productVariantId identificador da variante (SKU)
 * @param productName nome do produto
 * @param sku código SKU da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param unitPrice preço unitário de venda da variante
 * @param unitCost custo unitário da variante
 * @param availableQuantity quantidade disponível em estoque para venda
 * @param sellable indica se o item pode ser vendido (produto/variante ativos e com estoque disponível)
 */
public record SalesItemView(UUID productId, UUID productVariantId, String productName,
		String sku, String color, String size, BigDecimal unitPrice, BigDecimal unitCost,
		long availableQuantity, boolean sellable) {}
