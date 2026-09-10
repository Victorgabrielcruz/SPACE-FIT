package com.spacefit.catalog.api.admin;

import com.spacefit.catalog.application.model.CategoryView;

import java.time.Instant;
import java.util.UUID;

/**
 * Resposta retornada ao administrador com os dados completos de uma categoria de produtos.
 *
 * @param id                 identificador único (UUID) da categoria
 * @param name               nome da categoria
 * @param description        descrição da categoria
 * @param imageUrl           URL da imagem representativa da categoria
 * @param imageAlt           texto alternativo da imagem da categoria
 * @param parentId           identificador da categoria pai, ou {@code null} se for uma categoria raiz
 * @param position           posição de exibição da categoria entre suas irmãs
 * @param publicPath         caminho público (slug hierárquico) usado para navegação/URL da categoria
 * @param productCount       quantidade total de produtos associados à categoria
 * @param activeProductCount quantidade de produtos ativos associados à categoria
 * @param active             indica se a categoria está ativa
 * @param publiclyVisible    indica se a categoria é visível publicamente na loja
 * @param createdAt          instante de criação da categoria
 * @param updatedAt          instante da última atualização da categoria
 */
public record AdminCategoryResponse(UUID id, String name, String description, String imageUrl,
		String imageAlt, UUID parentId,
		int position, String publicPath, long productCount, long activeProductCount,
		boolean active, boolean publiclyVisible, Instant createdAt, Instant updatedAt) {

	/**
	 * Converte a projeção de aplicação {@link CategoryView} na resposta de API correspondente.
	 *
	 * @param view projeção com os dados da categoria
	 * @return resposta de categoria pronta para serialização
	 */
	static AdminCategoryResponse from(CategoryView view) {
		return new AdminCategoryResponse(view.id(), view.name(), view.description(), view.imageUrl(),
				view.imageAlt(), view.parentId(),
				view.position(), view.publicPath(), view.productCount(), view.activeProductCount(),
				view.active(), view.publiclyVisible(), view.createdAt(), view.updatedAt());
	}
}
