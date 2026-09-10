package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.InventoryItemView;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Resposta retornada ao administrador com os dados consolidados de um item de estoque
 * (variante de produto), combinando informações de produto, categoria, variante e estoque
 * para exibição em telas de gestão de inventário.
 *
 * @param stockId            identificador único (UUID) do registro de estoque
 * @param productId          identificador (UUID) do produto ao qual a variante pertence
 * @param productName        nome do produto
 * @param categoryId         identificador (UUID) da categoria do produto
 * @param categoryName       nome da categoria do produto
 * @param productActive      indica se o produto está ativo
 * @param productPrice       preço padrão do produto
 * @param promotionalPrice   preço promocional do produto, quando aplicável
 * @param variantId          identificador (UUID) da variante do produto
 * @param sku                código SKU da variante
 * @param color              cor da variante
 * @param size               tamanho da variante
 * @param barcode            código de barras da variante
 * @param variantActive      indica se a variante está ativa
 * @param variantPrice       preço específico da variante
 * @param imageUrl           URL da imagem representativa da variante/produto
 * @param quantity           quantidade física em estoque
 * @param reservedQuantity   quantidade reservada (ex: em pedidos pendentes)
 * @param availableQuantity  quantidade disponível para venda (física menos reservada)
 * @param minimumStock       quantidade mínima configurada para alerta de estoque baixo
 * @param lowStock           indica se o estoque está abaixo do mínimo configurado
 * @param updatedAt          instante da última atualização do estoque
 * @param lastMovementAt     instante da última movimentação de estoque registrada
 */
public record AdminInventoryItemResponse(UUID stockId, UUID productId, String productName,
		UUID categoryId, String categoryName, boolean productActive, BigDecimal productPrice,
		BigDecimal promotionalPrice, UUID variantId, String sku, String color, String size,
		String barcode, boolean variantActive, BigDecimal variantPrice, String imageUrl,
		long quantity, long reservedQuantity, long availableQuantity, long minimumStock,
		boolean lowStock, Instant updatedAt, Instant lastMovementAt) {
	/**
	 * Converte a projeção de aplicação {@link InventoryItemView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados consolidados do item de estoque
	 * @return resposta de item de inventário pronta para serialização
	 */
	static AdminInventoryItemResponse from(InventoryItemView view) {
		return new AdminInventoryItemResponse(view.stockId(), view.productId(), view.productName(),
				view.categoryId(), view.categoryName(), view.productActive(), view.productPrice(),
				view.promotionalPrice(), view.variantId(), view.sku(), view.color(), view.size(),
				view.barcode(), view.variantActive(), view.variantPrice(), view.imageUrl(), view.quantity(),
				view.reservedQuantity(), view.availableQuantity(), view.minimumStock(), view.lowStock(),
				view.updatedAt(), view.lastMovementAt());
	}
}
