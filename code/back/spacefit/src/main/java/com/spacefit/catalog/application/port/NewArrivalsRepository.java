package com.spacefit.catalog.application.port;

import com.spacefit.catalog.StorefrontCategoryView;
import com.spacefit.catalog.StorefrontProductView;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Port de saída (outbound) que abstrai as consultas de leitura utilizadas para compor a vitrine
 * de "novidades" (lançamentos recentes) da loja, implementado por um adapter na camada de
 * infraestrutura com projeções voltadas ao módulo storefront.
 */
public interface NewArrivalsRepository {

	/**
	 * Busca produtos vendáveis criados a partir de determinada data, respeitando um limite de itens.
	 *
	 * @param createdFrom instante mínimo (inclusive) de criação do produto a considerar
	 * @param referenceTime instante de referência utilizado para avaliar vigência de promoções/vendas
	 * @param limit quantidade máxima de produtos a retornar
	 * @return lista de produtos vendáveis encontrados, respeitando o limite informado
	 */
	List<StorefrontProductView> findSellableProducts(Instant createdFrom, Instant referenceTime, int limit);

	/**
	 * Busca produtos vendáveis a partir de um conjunto específico de identificadores.
	 *
	 * @param productIds identificadores dos produtos a buscar
	 * @param referenceTime instante de referência utilizado para avaliar vigência de promoções/vendas
	 * @return lista de produtos vendáveis encontrados dentre os identificadores informados
	 */
	List<StorefrontProductView> findSellableProductsByIds(Collection<UUID> productIds, Instant referenceTime);

	/**
	 * Busca categorias públicas (visíveis na vitrine) a partir de um conjunto específico de
	 * identificadores.
	 *
	 * @param categoryIds identificadores das categorias a buscar
	 * @return lista de categorias públicas encontradas dentre os identificadores informados
	 */
	List<StorefrontCategoryView> findPublicCategoriesByIds(Collection<UUID> categoryIds);

	/**
	 * Busca todas as categorias públicas (visíveis na vitrine) do catálogo.
	 *
	 * @return lista de todas as categorias públicas
	 */
	List<StorefrontCategoryView> findPublicCategories();
}
