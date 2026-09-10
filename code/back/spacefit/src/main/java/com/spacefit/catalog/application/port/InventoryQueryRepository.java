package com.spacefit.catalog.application.port;

import com.spacefit.catalog.application.model.InventoryItemView;
import com.spacefit.catalog.application.model.InventorySearchCriteria;
import com.spacefit.catalog.application.model.InventorySummaryView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;

import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída (outbound) que abstrai as consultas de leitura do inventário/estoque
 * utilizadas em telas administrativas, implementado por um adapter na camada de infraestrutura
 * (tipicamente com consultas otimizadas para leitura, ex.: JPQL/SQL nativo).
 */
public interface InventoryQueryRepository {
	/**
	 * Busca itens de inventário de forma paginada, aplicando os filtros informados.
	 *
	 * @param criteria critérios de busca e ordenação a serem aplicados
	 * @param pageRequest parâmetros de paginação (página e tamanho)
	 * @return página com os itens de inventário encontrados
	 */
	PageResult<InventoryItemView> search(InventorySearchCriteria criteria, PageRequest pageRequest);

	/**
	 * Busca o item de inventário correspondente a uma variante específica.
	 *
	 * @param variantId identificador da variante (SKU)
	 * @return o item de inventário encontrado, ou {@link Optional#empty()} caso não exista
	 */
	Optional<InventoryItemView> findByVariantId(UUID variantId);

	/**
	 * Calcula o resumo agregado do inventário (quantidades físicas, reservadas e variantes
	 * em situação de estoque baixo/esgotado).
	 *
	 * @return resumo agregado do inventário
	 */
	InventorySummaryView summary();
}
