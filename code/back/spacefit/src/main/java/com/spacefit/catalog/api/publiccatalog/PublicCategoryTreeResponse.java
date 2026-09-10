package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.application.model.CategoryTreeView;

import java.util.List;
import java.util.UUID;

/**
 * Resposta pública que representa um nó da árvore hierárquica de categorias do
 * catálogo, exibida na vitrine (storefront) sem exigir autenticação, contendo
 * apenas categorias públicas e seus descendentes.
 *
 * @param id identificador da categoria
 * @param name nome de exibição da categoria
 * @param children lista de categorias filhas diretas, podendo ser vazia
 */
public record PublicCategoryTreeResponse(UUID id, String name, List<PublicCategoryTreeResponse> children) {

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public PublicCategoryTreeResponse {
		children = List.copyOf(children);
	}

	/**
	 * Converte a visão de árvore de categorias da camada de aplicação para o
	 * formato de resposta pública da API, aplicando a conversão recursivamente
	 * aos descendentes.
	 *
	 * @param view visão de árvore de categoria retornada pela camada de aplicação
	 * @return a resposta pública equivalente
	 */
	static PublicCategoryTreeResponse from(CategoryTreeView view) {
		return new PublicCategoryTreeResponse(view.id(), view.name(),
				view.children().stream().map(PublicCategoryTreeResponse::from).toList());
	}
}
