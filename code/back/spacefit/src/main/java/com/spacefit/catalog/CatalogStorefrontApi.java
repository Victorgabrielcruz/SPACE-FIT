package com.spacefit.catalog;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Boundary público do Catalog voltado à composição da vitrine (storefront), expondo produtos,
 * categorias e a seção de lançamentos (New Arrivals) sem revelar entidades JPA ou estado
 * administrativo do catálogo.
 */
public interface CatalogStorefrontApi {

	/**
	 * Obtém a seção de lançamentos (New Arrivals) da vitrine pública, aplicando fallback
	 * progressivo de janela de tempo (7, 30 e 90 dias) até encontrar produtos suficientes.
	 *
	 * @param limit número máximo de produtos a serem retornados na seção
	 * @param referenceTime instante de referência usado para calcular a janela de lançamentos
	 * @return visão da seção de lançamentos, incluindo o título e a janela de seleção efetivamente usada
	 */
	NewArrivalsView getNewArrivals(int limit, Instant referenceTime);

	/**
	 * Recupera as projeções públicas dos produtos informados, para composição de páginas da
	 * vitrine.
	 *
	 * @param productIds identificadores dos produtos a serem recuperados
	 * @param referenceTime instante de referência usado para avaliar preços promocionais e vigência
	 * @return projeções públicas dos produtos encontrados
	 */
	List<StorefrontProductView> getPublicProductsByIds(Collection<UUID> productIds, Instant referenceTime);

	/**
	 * Recupera as projeções públicas das categorias informadas.
	 *
	 * @param categoryIds identificadores das categorias a serem recuperadas
	 * @return projeções públicas das categorias encontradas
	 */
	List<StorefrontCategoryView> getPublicCategoriesByIds(Collection<UUID> categoryIds);

	/**
	 * Recupera todas as categorias públicas disponíveis na vitrine.
	 *
	 * @return projeções públicas de todas as categorias
	 */
	List<StorefrontCategoryView> getPublicCategories();
}
