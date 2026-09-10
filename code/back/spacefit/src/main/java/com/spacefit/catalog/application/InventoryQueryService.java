package com.spacefit.catalog.application;

import com.spacefit.catalog.application.model.InventoryItemView;
import com.spacefit.catalog.application.model.InventorySearchCriteria;
import com.spacefit.catalog.application.model.InventorySummaryView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.port.InventoryQueryRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Serviço de aplicação de leitura (read-only) para o painel de inventário do módulo
 * {@code catalog}, responsável por pesquisas paginadas, consulta de item por variante e o
 * resumo agregado de inventário. Coordena o port {@link InventoryQueryRepository}, dedicado a
 * consultas otimizadas de leitura.
 */
public class InventoryQueryService {
	private final InventoryQueryRepository inventory;

	/** @param inventory porta de leitura otimizada do inventário */
	public InventoryQueryService(InventoryQueryRepository inventory) {
		this.inventory = inventory;
	}

	/**
	 * Pesquisa itens de inventário de acordo com os critérios e paginação informados.
	 *
	 * @param criteria critérios de busca de inventário
	 * @param pageRequest parâmetros de paginação
	 * @return página de visões de item de inventário
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public PageResult<InventoryItemView> search(InventorySearchCriteria criteria, PageRequest pageRequest) {
		return inventory.search(criteria, pageRequest);
	}

	/**
	 * Consulta o item de inventário de uma variante específica.
	 *
	 * @param variantId identificador da variante
	 * @return a visão do item de inventário da variante
	 * @throws CatalogResourceNotFoundException se a variante não possuir inventário
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public InventoryItemView get(UUID variantId) {
		return inventory.findByVariantId(variantId)
				.orElseThrow(() -> new CatalogResourceNotFoundException("Inventory variant", variantId));
	}

	/**
	 * Obtém o resumo agregado do inventário (ex.: totais e indicadores de estoque baixo).
	 *
	 * @return o resumo agregado de inventário
	 */
	@Transactional(readOnly = true)
	@PreAuthorize(CatalogPermissions.HAS_STOCK_READ)
	public InventorySummaryView summary() {
		return inventory.summary();
	}
}
