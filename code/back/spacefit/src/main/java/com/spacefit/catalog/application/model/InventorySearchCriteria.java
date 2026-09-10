package com.spacefit.catalog.application.model;

import java.util.UUID;

/**
 * Critério de busca para consulta paginada de itens de inventário/estoque.
 *
 * <p>O construtor compacto aplica valores padrão quando {@code status} ou {@code sort}
 * não são informados, evitando a propagação de {@code null} para a camada de persistência.</p>
 *
 * @param query termo textual de busca livre (nome do produto, SKU, código de barras, etc.)
 * @param categoryId identificador da categoria para filtrar os itens, ou {@code null} para todas
 * @param status filtro de status do estoque (ex.: disponível, baixo, esgotado); padrão {@link InventoryStatus#ALL}
 * @param sort critério de ordenação do resultado; padrão {@link InventorySort#NAME_ASC}
 */
public record InventorySearchCriteria(String query, UUID categoryId, InventoryStatus status,
		InventorySort sort) {
	/** Valida e normaliza os componentes recebidos pelo construtor canônico. */
	public InventorySearchCriteria {
		status = status == null ? InventoryStatus.ALL : status;
		sort = sort == null ? InventorySort.NAME_ASC : sort;
	}
}
