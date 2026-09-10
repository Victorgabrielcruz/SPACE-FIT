package com.spacefit.catalog.application.model;

/** Campos disponíveis para ordenação de resultados de busca de produtos. */
public enum ProductSortField {
	/** Ordena pela data de criação do produto. */
	CREATED_AT("createdAt"),
	/** Ordena pela data da última atualização do produto. */
	UPDATED_AT("updatedAt"),
	/** Ordena pelo nome do produto. */
	NAME("name"),
	/** Ordena pelo preço de venda do produto. */
	PRICE("price");

	private final String property;

	/** @param property propriedade persistente usada na ordenação */
	ProductSortField(String property) {
		this.property = property;
	}

	/**
	 * Retorna o nome da propriedade correspondente utilizada na camada de persistência.
	 *
	 * @return nome da propriedade associada a este campo de ordenação
	 */
	public String property() {
		return property;
	}
}
