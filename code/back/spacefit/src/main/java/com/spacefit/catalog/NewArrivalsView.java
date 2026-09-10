package com.spacefit.catalog;

import java.util.List;

/**
 * Visão da seção de lançamentos (New Arrivals) da vitrine pública, contendo o título exibido,
 * a janela de tempo efetivamente aplicada na seleção e os produtos resultantes.
 *
 * @param title título exibido para a seção de lançamentos
 * @param selectionWindow janela de tempo efetivamente usada para selecionar os produtos
 * @param products produtos incluídos na seção de lançamentos
 */
public record NewArrivalsView(String title, NewArrivalsSelectionWindow selectionWindow,
		List<StorefrontProductView> products) {

	/**
	 * Garante que a lista de produtos seja imutável.
	 */
	public NewArrivalsView {
		products = List.copyOf(products);
	}
}
