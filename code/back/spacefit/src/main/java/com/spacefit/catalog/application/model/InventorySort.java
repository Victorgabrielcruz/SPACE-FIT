package com.spacefit.catalog.application.model;

/** Critérios de ordenação disponíveis para a listagem de itens de inventário/estoque. */
public enum InventorySort {
	/** Ordena por nome do produto, em ordem alfabética crescente. */
	NAME_ASC,
	/** Ordena pela quantidade em estoque, da menor para a maior. */
	QUANTITY_ASC,
	/** Ordena pela quantidade em estoque, da maior para a menor. */
	QUANTITY_DESC,
	/** Ordena pela data da última atualização do estoque, da mais recente para a mais antiga. */
	UPDATED_DESC
}
