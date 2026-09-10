package com.spacefit.catalog.application.model;

/** Filtros de status de estoque utilizados na busca de itens de inventário. */
public enum InventoryStatus {
	/** Nenhum filtro de status aplicado; retorna itens em qualquer situação de estoque. */
	ALL,
	/** Itens com quantidade disponível acima do limiar mínimo configurado. */
	AVAILABLE,
	/** Itens com quantidade disponível abaixo do limiar mínimo configurado (estoque baixo). */
	LOW,
	/** Itens sem quantidade disponível para venda (estoque esgotado). */
	OUT,
	/** Itens vinculados a produtos ou variantes inativas. */
	INACTIVE
}
