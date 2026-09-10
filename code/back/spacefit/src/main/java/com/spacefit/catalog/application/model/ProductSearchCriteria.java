package com.spacefit.catalog.application.model;

import java.util.UUID;

/**
 * Critério de busca para consulta paginada de produtos do catálogo.
 *
 * <p>O construtor compacto aplica valores padrão quando {@code sortBy} ou {@code sortDirection}
 * não são informados, ordenando por padrão pela data de criação em ordem decrescente.</p>
 *
 * @param query termo textual de busca livre (nome, descrição, marca, SKU, etc.)
 * @param categoryId identificador da categoria para filtrar os produtos, ou {@code null} para todas
 * @param active filtro de produtos ativos/inativos, ou {@code null} para não filtrar por status
 * @param featured filtro de produtos em destaque, ou {@code null} para não filtrar por destaque
 * @param sortBy campo utilizado para ordenação do resultado; padrão {@link ProductSortField#CREATED_AT}
 * @param sortDirection direção da ordenação; padrão {@link SortDirection#DESC}
 */
public record ProductSearchCriteria(String query, UUID categoryId, Boolean active, Boolean featured,
		ProductSortField sortBy, SortDirection sortDirection) {

	/**
	 * Construtor de conveniência que aplica a ordenação padrão (mais recentes primeiro).
	 *
	 * @param query termo textual de busca livre (nome, descrição, marca, SKU, etc.)
	 * @param categoryId identificador da categoria para filtrar os produtos, ou {@code null} para todas
	 * @param active filtro de produtos ativos/inativos, ou {@code null} para não filtrar por status
	 * @param featured filtro de produtos em destaque, ou {@code null} para não filtrar por destaque
	 */
	public ProductSearchCriteria(String query, UUID categoryId, Boolean active, Boolean featured) {
		this(query, categoryId, active, featured, ProductSortField.CREATED_AT, SortDirection.DESC);
	}

	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public ProductSearchCriteria {
		sortBy = sortBy == null ? ProductSortField.CREATED_AT : sortBy;
		sortDirection = sortDirection == null ? SortDirection.DESC : sortDirection;
	}
}
