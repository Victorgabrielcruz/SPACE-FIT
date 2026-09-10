package com.spacefit.catalog;

import java.util.UUID;

/**
 * Projeção pública de categoria usada na composição da vitrine (storefront).
 *
 * @param id identificador da categoria
 * @param name nome da categoria
 * @param publicPath caminho público (slug) usado para navegação na vitrine
 * @param imageUrl URL da imagem representativa da categoria
 * @param imageAlt texto alternativo da imagem da categoria
 * @param parentId identificador da categoria pai, ou {@code null} se for uma categoria de nível raiz
 * @param position posição de exibição da categoria na vitrine
 */
public record StorefrontCategoryView(UUID id, String name, String publicPath, String imageUrl,
		String imageAlt, UUID parentId, int position) {

	/**
	 * Cria uma visão de categoria de nível raiz, sem categoria pai e na posição inicial.
	 *
	 * @param id identificador da categoria
	 * @param name nome da categoria
	 * @param publicPath caminho público (slug) usado para navegação na vitrine
	 * @param imageUrl URL da imagem representativa da categoria
	 * @param imageAlt texto alternativo da imagem da categoria
	 */
	public StorefrontCategoryView(UUID id, String name, String publicPath, String imageUrl,
			String imageAlt) {
		this(id, name, publicPath, imageUrl, imageAlt, null, 0);
	}

	/**
	 * Cria uma visão de categoria de nível raiz, sem texto alternativo de imagem, sem categoria
	 * pai e na posição inicial.
	 *
	 * @param id identificador da categoria
	 * @param name nome da categoria
	 * @param publicPath caminho público (slug) usado para navegação na vitrine
	 * @param imageUrl URL da imagem representativa da categoria
	 */
	public StorefrontCategoryView(UUID id, String name, String publicPath, String imageUrl) {
		this(id, name, publicPath, imageUrl, null, null, 0);
	}
}
