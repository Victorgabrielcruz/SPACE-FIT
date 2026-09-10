package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.NewArrivalsSelectionWindow;
import com.spacefit.catalog.NewArrivalsView;

import java.util.List;

/**
 * Resposta pública com a seleção de novidades (produtos recém-chegados) exibida
 * na vitrine, contendo apenas produtos ativos e dados públicos, sem informações
 * internas de custo ou estoque reservado.
 *
 * @param title título de exibição da seleção de novidades
 * @param selectionWindow janela temporal usada para selecionar os produtos como novidades
 * @param products lista de produtos públicos selecionados como novidades
 */
public record NewArrivalsResponse(String title, NewArrivalsSelectionWindow selectionWindow,
		List<PublicProductResponse> products) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public NewArrivalsResponse {
		products = List.copyOf(products);
	}

	/**
	 * Converte a visão de novidades da camada de aplicação para o formato de
	 * resposta pública da API.
	 *
	 * @param view visão de novidades retornada pela camada de aplicação
	 * @return a resposta pública equivalente
	 */
	static NewArrivalsResponse from(NewArrivalsView view) {
		return new NewArrivalsResponse(view.title(), view.selectionWindow(),
				view.products().stream().map(PublicProductResponse::from).toList());
	}
}
