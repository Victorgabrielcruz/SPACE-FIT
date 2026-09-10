package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.InventorySummaryView;

/**
 * Resposta retornada ao administrador com um resumo consolidado do estoque de todo o catálogo.
 *
 * @param physicalQuantity   soma da quantidade física em estoque de todas as variantes
 * @param reservedQuantity   soma da quantidade reservada de todas as variantes
 * @param totalVariants      quantidade total de variantes com registro de estoque
 * @param lowStockVariants   quantidade de variantes com estoque abaixo do mínimo configurado
 * @param outOfStockVariants quantidade de variantes sem estoque disponível
 */
public record AdminInventorySummaryResponse(long physicalQuantity, long reservedQuantity,
		long totalVariants, long lowStockVariants, long outOfStockVariants) {
	/**
	 * Converte a projeção de aplicação {@link InventorySummaryView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados agregados de estoque
	 * @return resposta de resumo de inventário pronta para serialização
	 */
	static AdminInventorySummaryResponse from(InventorySummaryView view) {
		return new AdminInventorySummaryResponse(view.physicalQuantity(), view.reservedQuantity(),
				view.totalVariants(), view.lowStockVariants(), view.outOfStockVariants());
	}
}
