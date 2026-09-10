package com.spacefit.catalog.application.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * View de leitura consolidada de um item de estoque para telas de inventário, combinando
 * dados do produto, da categoria, da variante e do saldo de estoque em uma única projeção.
 *
 * @param stockId identificador do registro de estoque
 * @param productId identificador do produto ao qual a variante pertence
 * @param productName nome do produto
 * @param categoryId identificador da categoria do produto
 * @param categoryName nome da categoria do produto
 * @param productActive indica se o produto está ativo
 * @param productPrice preço de venda padrão do produto
 * @param promotionalPrice preço promocional do produto, quando aplicável
 * @param variantId identificador da variante (SKU) de estoque
 * @param sku código SKU da variante
 * @param color cor da variante
 * @param size tamanho da variante
 * @param barcode código de barras da variante
 * @param variantActive indica se a variante está ativa
 * @param variantPrice preço específico da variante, quando diferente do preço do produto
 * @param imageUrl URL da imagem representativa da variante/produto
 * @param quantity quantidade física em estoque
 * @param reservedQuantity quantidade atualmente reservada (ex.: para pedidos em processamento)
 * @param availableQuantity quantidade disponível para venda (física menos reservada)
 * @param minimumStock quantidade mínima configurada como limiar de estoque baixo
 * @param lowStock indica se o item está abaixo do limiar de estoque mínimo
 * @param updatedAt instante da última atualização do registro de estoque
 * @param lastMovementAt instante da última movimentação de estoque registrada para a variante
 */
public record InventoryItemView(UUID stockId, UUID productId, String productName, UUID categoryId,
		String categoryName, boolean productActive, BigDecimal productPrice, BigDecimal promotionalPrice,
		UUID variantId, String sku, String color, String size, String barcode, boolean variantActive,
		BigDecimal variantPrice, String imageUrl, long quantity, long reservedQuantity,
		long availableQuantity, long minimumStock, boolean lowStock, Instant updatedAt,
		Instant lastMovementAt) {}
