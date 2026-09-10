package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * View de leitura utilizada para cotação/orçamento de um item, combinando dados do produto,
 * da variante e da disponibilidade em estoque para a quantidade solicitada.
 *
 * @param productId identificador do produto cotado
 * @param productVariantId identificador da variante (SKU) cotada
 * @param productName nome do produto
 * @param sku código SKU da variante
 * @param imageUrl URL da imagem representativa da variante/produto
 * @param unitPrice preço unitário de venda considerado na cotação
 * @param unitCost custo unitário da variante
 * @param requestedQuantity quantidade solicitada para a cotação
 * @param availableQuantity quantidade disponível em estoque para venda
 * @param sellable indica se o item pode ser vendido (produto/variante ativos e com estoque disponível)
 */
public record QuoteView(UUID productId, UUID productVariantId, String productName, String sku,
		String imageUrl, BigDecimal unitPrice, BigDecimal unitCost, long requestedQuantity,
		long availableQuantity, boolean sellable) {}
