package com.spacefit.catalog.api.publiccatalog;

import com.spacefit.catalog.application.model.CategoryView;

import java.util.UUID;

/**
 * Resposta pública de uma categoria do catálogo, exibida na vitrine (storefront)
 * sem exigir autenticação, contendo apenas dados públicos de categorias visíveis.
 *
 * @param id identificador da categoria
 * @param name nome de exibição da categoria
 * @param description descrição pública da categoria
 * @param imageUrl URL da imagem de destaque da categoria
 * @param imageAlt texto alternativo da imagem de destaque da categoria
 * @param parentId identificador da categoria pai, ou {@code null} quando é uma categoria raiz
 * @param publicPath caminho público amigável da categoria
 * @param productCount quantidade de produtos ativos disponíveis na categoria
 */
public record PublicCategoryResponse(UUID id, String name, String description, String imageUrl,
		String imageAlt, UUID parentId, String publicPath, long productCount) {

	/**
	 * Converte a visão de categoria da camada de aplicação para o formato de
	 * resposta pública da API.
	 *
	 * @param view visão de categoria retornada pela camada de aplicação
	 * @return a resposta pública equivalente
	 */
	static PublicCategoryResponse from(CategoryView view) {
		return new PublicCategoryResponse(view.id(), view.name(), view.description(), view.imageUrl(),
				view.imageAlt(), view.parentId(), view.publicPath(), view.activeProductCount());
	}
}
